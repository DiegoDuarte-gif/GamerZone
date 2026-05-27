package com.trabalhomontanha.gamerzone.ui;

import com.trabalhomontanha.gamerzone.model.Game;
import com.trabalhomontanha.gamerzone.model.GameRecommendation;
import com.trabalhomontanha.gamerzone.service.GameService;
import java.util.List;

public class ConsoleUI {
    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String CYAN = "\u001B[36m";
    public static final String YELLOW = "\u001B[33m";
    public static final String GREEN = "\u001B[32m";
    public static final String RED = "\u001B[31m";
    public static final String BLUE = "\u001B[34m";
    public static final String GRAY = "\u001B[90m";

    public static void printBanner() {
        System.out.println(CYAN + BOLD);
        System.out.println("  ____                         _____                 ");
        System.out.println(" / ___| __ _ _ __ ___   ___   |__  /___  _ __   ___ ");
        System.out.println("| |  _ / _` | '_ ` _ \\ / _ \\    / // _ \\| '_ \\ / _ \\");
        System.out.println("| |_| | (_| | | | | | |  __/   / /| (_) | | | |  __/");
        System.out.println(" \\____|\\__,_|_| |_| |_|\\___|  /____\\___/|_| |_|\\___|");
        System.out.println(RESET);
        System.out.println(GRAY + "Biblioteca de Jogos Steam v1.0" + RESET);
    }

    public static void printSectionHeader(String title) {
        System.out.println();
        System.out.println(CYAN + "============================================================" + RESET);
        System.out.println(CYAN + BOLD + title + RESET);
        System.out.println(CYAN + "============================================================" + RESET);
    }

    public static void printMenuOption(String key, String label) {
        System.out.printf(" %s[%s]%s %s%n", YELLOW, key, RESET, label);
    }

    public static void printSuccess(String msg) { System.out.println(GREEN + "OK: " + msg + RESET); }
    public static void printError(String msg) { System.out.println(RED + "ERRO: " + msg + RESET); }
    public static void printInfo(String msg) { System.out.println(BLUE + "INFO: " + msg + RESET); }
    public static void printDivider() { System.out.println(GRAY + "------------------------------------------------------------" + RESET); }

    public static void printGameCard(int index, Game game, boolean inLibrary) {
        String fav = inLibrary ? YELLOW + " [NA BIBLIOTECA]" + RESET : "";
        System.out.printf("%n%s%d.%s %s%s%s%s%n", CYAN, index, RESET, BOLD, game.getName(), RESET, fav);
        System.out.printf(" %sGeneros:%s %s%n", GRAY, RESET, game.getGenres() != null ? game.getGenres() : "N/A");
        System.out.printf(" %sAvaliacao:%s %s %.0f%% (%s avaliacoes) - %s%n",
            GRAY, RESET, game.getScoreBar(), game.getPositiveRatio() * 100,
            formatNumber(game.getTotalReviews()), game.getRatingLabel());
        if (game.getShortDescription() != null && !game.getShortDescription().isBlank()) {
            System.out.printf(" %s%s%s%n", GRAY, game.getShortDescription(), RESET);
        }
    }

    public static void printGamesPage(List<Game> games, int userId, GameService service, int page, int pageSize) {
        int start = page * pageSize;
        int end = Math.min(start + pageSize, games.size());
        for (int i = start; i < end; i++) {
            Game game = games.get(i);
            printGameCard(i + 1, game, service.isInLibrary(userId, game.getAppId()));
        }
        System.out.printf("%n%sExibindo %d-%d de %d jogos%s%n", GRAY, start + 1, end, games.size(), RESET);
    }

    public static void printRecommendationCard(int index, GameRecommendation recommendation, boolean inLibrary) {
        printGameCard(index, recommendation.getGame(), inLibrary);
        System.out.printf(" %sSimilaridade:%s %.1f pontos%n", GRAY, RESET, recommendation.getScore());
        for (String reason : recommendation.getReasons()) {
            System.out.printf(" %s- %s%s%n", BLUE, reason, RESET);
        }
    }

    public static void printRecommendationsPage(
        List<GameRecommendation> recommendations,
        int userId,
        GameService service,
        int page,
        int pageSize
    ) {
        int start = page * pageSize;
        int end = Math.min(start + pageSize, recommendations.size());
        for (int i = start; i < end; i++) {
            GameRecommendation recommendation = recommendations.get(i);
            Game game = recommendation.getGame();
            printRecommendationCard(i + 1, recommendation, service.isInLibrary(userId, game.getAppId()));
        }
        System.out.printf("%n%sExibindo %d-%d de %d recomendacoes%s%n",
            GRAY, start + 1, end, recommendations.size(), RESET);
    }

    private static String formatNumber(int n) {
        if (n >= 1_000_000) return String.format("%.1fM", n / 1_000_000.0);
        if (n >= 1_000) return String.format("%.1fk", n / 1_000.0);
        return String.valueOf(n);
    }
}
