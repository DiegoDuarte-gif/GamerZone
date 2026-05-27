package com.trabalhomontanha.gamerzone.model;

public class Game {
    
    private int appId;
    private String name;
    private String genres;
    private double positiveRatio; // 0.0 - 1.0
    private int totalReviews;
    private String shortDescription;

    public Game() {}

    public Game(int appId, String name, String genres, double positiveRatio,
                int totalReviews, String shortDescription) {
        this.appId = appId;
        this.name = name;
        this.genres = genres;
        this.positiveRatio = positiveRatio;
        this.totalReviews = totalReviews;
        this.shortDescription = shortDescription;
    }

    public int getAppId() { return appId; }
    public void setAppId(int appId) { this.appId = appId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGenres() { return genres; }
    public void setGenres(String genres) { this.genres = genres; }

    public double getPositiveRatio() { return positiveRatio; }
    public void setPositiveRatio(double positiveRatio) { this.positiveRatio = positiveRatio; }

    public int getTotalReviews() { return totalReviews; }
    public void setTotalReviews(int totalReviews) { this.totalReviews = totalReviews; }

    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }

    public String getScoreBar() {
        int filled = (int) (positiveRatio * 10);
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < 10; i++) bar.append(i < filled ? "█" : "░");
        bar.append("]");
        return bar.toString();
    }

    public String getRatingLabel() {
        if (positiveRatio >= 0.95) return "Extremamente Positivo";
        if (positiveRatio >= 0.85) return "Muito Positivo";
        if (positiveRatio >= 0.70) return "Positivo";
        if (positiveRatio >= 0.40) return "Misto";
        return "Negativo";
    }
}