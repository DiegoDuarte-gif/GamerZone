package com.trabalhomontanha.gamerzone.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.trabalhomontanha.gamerzone.model.Game;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SteamApiClient {
    private static final String APP_LIST_URL = "https://api.steampowered.com/ISteamApps/GetAppList/v2/";
    private static final String APP_DETAIL_URL = "https://store.steampowered.com/api/appdetails?appids=%d&cc=br&l=portuguese";
    private static final String REVIEWS_URL = "https://store.steampowered.com/appreviews/%d?json=1&language=all&purchase_type=all";

    private final HttpClient http;

    public SteamApiClient() {
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    }

    public List<Integer> fetchPopularAppIds(int limit) {
        try {
            String body = get(APP_LIST_URL);
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            JsonArray apps = root.getAsJsonObject("applist").getAsJsonArray("apps");
            List<Integer> ids = new ArrayList<>();
            for (JsonElement element : apps) {
                JsonObject app = element.getAsJsonObject();
                if (app.has("appid") && app.has("name") && !app.get("name").getAsString().isBlank()) {
                    ids.add(app.get("appid").getAsInt());
                }
            }
            Collections.shuffle(ids);
            return ids.subList(0, Math.min(limit, ids.size()));
        } catch (Exception e) {
            System.err.println("Erro ao buscar lista de apps: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    public Game fetchGameDetail(int appId) {
        try {
            String detailBody = get(String.format(APP_DETAIL_URL, appId));
            JsonObject detailRoot = JsonParser.parseString(detailBody).getAsJsonObject();
            JsonObject appData = detailRoot.getAsJsonObject(String.valueOf(appId));
            if (appData == null || !appData.has("success") || !appData.get("success").getAsBoolean()) {
                return null;
            }

            JsonObject data = appData.getAsJsonObject("data");
            if (data == null || !"game".equalsIgnoreCase(getString(data, "type"))) {
                return null;
            }

            String name = getString(data, "name");
            if (name.isBlank()) return null;

            String description = cleanDescription(getString(data, "short_description"));
            String genres = readGenres(data);
            double[] reviewData = fetchReviewScore(appId);

            return new Game(appId, name, genres, reviewData[0], (int) reviewData[1], description);
        } catch (Exception e) {
            System.err.println("Erro ao buscar detalhes do app " + appId + ": " + e.getMessage());
            return null;
        }
    }

    private double[] fetchReviewScore(int appId) {
        try {
            String body = get(String.format(REVIEWS_URL, appId));
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            JsonObject summary = root.getAsJsonObject("query_summary");
            if (summary == null) return new double[] {0, 0};

            int total = summary.has("total_reviews") ? summary.get("total_reviews").getAsInt() : 0;
            int positive = summary.has("total_positive") ? summary.get("total_positive").getAsInt() : 0;
            double ratio = total > 0 ? (double) positive / total : 0;
            return new double[] {ratio, total};
        } catch (Exception e) {
            return new double[] {0, 0};
        }
    }

    private String readGenres(JsonObject data) {
        if (!data.has("genres") || !data.get("genres").isJsonArray()) return "";
        List<String> genres = new ArrayList<>();
        for (JsonElement element : data.getAsJsonArray("genres")) {
            JsonObject genre = element.getAsJsonObject();
            String description = getString(genre, "description");
            if (!description.isBlank()) genres.add(description);
        }
        return String.join(", ", genres);
    }

    private String cleanDescription(String description) {
        String cleaned = description.replaceAll("<[^>]+>", "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .trim();
        return cleaned.length() > 160 ? cleaned.substring(0, 157) + "..." : cleaned;
    }

    private String getString(JsonObject object, String property) {
        if (!object.has(property) || object.get(property).isJsonNull()) return "";
        return object.get(property).getAsString();
    }

    private String get(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(20))
            .header("User-Agent", "GamerZone/1.0")
            .GET()
            .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("HTTP " + response.statusCode());
        }
        return response.body();
    }
}
