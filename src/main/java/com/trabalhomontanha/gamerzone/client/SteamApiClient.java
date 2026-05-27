package com.trabalhomontanha.gamerzone.client;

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
import java.util.List;

public class SteamApiClient {
    private static final String APP_DETAIL_URL = "https://store.steampowered.com/api/appdetails?appids=%d&cc=br&l=portuguese";
    private static final String REVIEWS_URL = "https://store.steampowered.com/appreviews/%d?json=1&language=all&purchase_type=all";
    private static final List<Integer> POPULAR_GAME_APP_IDS = List.of(
        730, 570, 578080, 271590, 1172470, 1245620, 1086940, 292030, 105600, 413150,
        359550, 252490, 1091500, 381210, 346110, 367520, 4000, 322330, 892970, 236390,
        444090, 218620, 304930, 394360, 489830, 582010, 814380, 227300, 945360, 553850,
        1145360, 632360, 242760, 1326470, 550, 620, 440, 239140, 1240440, 1551360,
        220, 250900, 294100, 648800, 1794680, 1174180, 1172620, 1085660, 1151340, 377160,
        620980, 524220, 960090, 976730, 646570, 211820, 632470, 1229490, 1248130
    );

    private final HttpClient http;

    public SteamApiClient() {
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    }

    public List<Integer> fetchPopularAppIds(int limit) {
        return POPULAR_GAME_APP_IDS.subList(0, Math.min(limit, POPULAR_GAME_APP_IDS.size()));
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
