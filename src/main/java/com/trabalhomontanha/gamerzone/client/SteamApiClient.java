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
        620980, 524220, 960090, 976730, 646570, 211820, 632470, 1229490, 1248130, 594650,
        435150, 255710, 949230, 289070, 8930, 251570, 1142710, 364360, 594570, 306130,
        230410, 291550, 1097150, 438100, 552520, 220240, 236850, 281990, 39210, 1172380,
        1237970, 1222670, 582160, 812140, 2208920, 1817070, 1817190, 1593500, 1687950,
        1446780, 1282100, 617290, 552500, 1361210, 548430, 1568590, 1966720, 739630,
        1286830, 1599340, 1284210, 704270, 1151640, 2420110, 2050650, 883710, 952060,
        1196590, 418370, 205100, 403640, 367500, 2054970, 1716740, 782330, 379720,
        268500, 200510, 477160, 264710, 848450, 1284190, 518790, 1238840, 1238810,
        1517290, 1222680, 1846380, 1938090, 311210, 427520, 526870, 1366540, 220200,
        954850, 244850, 361420, 244210, 805550, 1293830, 1501750, 1774580, 1129580,
        1203620, 1623730, 990080, 1092790, 774361, 2114740, 588650, 311690, 504230,
        268910, 391540, 1057090, 387290, 356190, 241930, 208650, 200260, 35140, 22380,
        916440, 323190, 1466860, 813780, 466560, 1190970, 613100, 1190000, 645630,
        1190460, 1850570, 753640, 847370, 275850, 383870, 287700, 1295510, 1325200,
        485510, 678950, 1244800, 629760
    );

    private final HttpClient http;

    public SteamApiClient() {
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    }

    public int countPopularAppIds() {
        return POPULAR_GAME_APP_IDS.size();
    }

    public List<Integer> fetchPopularAppIds(int startIndex, int limit) {
        if (startIndex >= POPULAR_GAME_APP_IDS.size() || limit <= 0) {
            return List.of();
        }

        int safeStart = Math.max(startIndex, 0);
        int endIndex = Math.min(safeStart + limit, POPULAR_GAME_APP_IDS.size());
        return POPULAR_GAME_APP_IDS.subList(safeStart, endIndex);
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
