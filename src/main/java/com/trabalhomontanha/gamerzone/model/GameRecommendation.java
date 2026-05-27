package com.trabalhomontanha.gamerzone.model;

import java.util.List;

public class GameRecommendation {
    private final Game game;
    private final double score;
    private final List<String> reasons;

    public GameRecommendation(Game game, double score, List<String> reasons) {
        this.game = game;
        this.score = score;
        this.reasons = reasons;
    }

    public Game getGame() {
        return game;
    }

    public double getScore() {
        return score;
    }

    public List<String> getReasons() {
        return reasons;
    }
}
