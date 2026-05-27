package com.trabalhomontanha.gamerzone.client;

import com.trabalhomontanha.gamerzone.model.Game;
import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

public class SteamApiClient {
    
    private static final String APP_LIST_URL =
        "https://api.steampowered.com/ISteamApps/GetAppList/v2/";
    private static final String APP_DETAIL_URL =
        "https://store.steampowered.com/api/appdetails?appids=%d&cc=br&l=portuguese";
    private static final String REVIEWS_URL =
        "https://store.steampowered.com/appreviews/%d?json=1&language=all&purchase_type=all";

    private final HttpClient http;
    private final Gson gson;

    public SteamApiClient() {
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
        this.gson = new Gson();
    }

    // ── Public API ───────────────────────────────────────────────────────────
    public List<Integer> fetchPopularAppIds(int limit) {
        try {
            String body = get(APP_LIST_URL);
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            JsonArray apps = root.getAsJsonObject("applist")
                                 .getAsJsonArray("apps");
            List<Integer> ids = new ArrayList<>();
            for (JsonElement el : apps) {
                ids.add(el.getAsJsonObject().get("appid").getAsInt());
            }
            Collections.shuffle(ids);
            return ids.subList(0, Math.min(limit * 10, ids.size()));
        } catch (Exception e) {
            System.err.println("Erro ao buscar lista de apps: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    public Game fetchGameDetail(int appId) {
        try {
            // 1. App details
            String detailBody = get(String.format(APP_DETAIL_URL, appId));
            JsonObject detailRoot = JsonParser.parseString(detailBody).getAsJsonObject();
            JsonObject appData = detailRoot.getAsJsonObject(String.valueOf(appId));
            if (appData == null || !appData.get("success").getAsBoolean()) return null;

            JsonObject data = appData.getAsJsonObject("data");
            if (!"game".equalsIgnoreCase(data.get("type").getAsString())) return null;

            String name = data.get("name").getAsString();
            String desc = data.has("short_description")
                ? data.get("short_description").getAsString() : "";

            // Clean HTML tags
            desc = desc.replaceAll("<[^>]+>", "").trim();
            if (desc.length() > 120) desc = desc.substring(0, 120) + "...";

            // Genres
            String genres = "";
            if (data.has("genres")) {
                List<String> genreList = new ArrayList<>();
                for (JsonElement g : data.getAsJsonArray("genres")) {
                    genreList.add(g.getAsJsonObject().get("description").getAsString());
                }
                genres = String.join(", ", genreList);
            }

            // 2. Reviews
            double[] reviewData = fetchReviewScore(appId