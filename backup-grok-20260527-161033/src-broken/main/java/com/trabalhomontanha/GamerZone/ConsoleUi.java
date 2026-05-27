package com.trabalhomontanha.gamerzone.ui;

import com.trabalhomontanha.gamerzone.model.Game;
import com.trabalhomontanha.gamerzone.service.GameService;
import java.util.List;

public class ConsoleUI {
    
    // ── ANSI Colors ──────────────────────────────────────────────────────────
    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String CYAN = "\u001B[36m";
    public static final String YELLOW = "\u001B[33m";
    public static final String GREEN = "\u001B[32m";
    public static final String RED = "\u001B[31m";
    public static final String MAGENTA = "\u001B[35m";
    public static final String BLUE = "\u001B[34m";
    public static final String GRAY = "\u001B[90m";

    // ── Headers ──────────────────────────────────────────────────────────────
    public static void printBanner() {
        System.out.println(CYAN + BOLD);
        System.out.println(" ███████╗████████╗███████╗ █████╗ ███╗ ███╗");
        System.out.println(" ██╔════╝╚══██╔══╝██╔════╝██╔══██╗████╗ ████║");
        System.out.println(" ███████╗ ██║ █████╗ ███████║██╔████╔██║");
        System.out.println(" ╚════██║ ██║ ██╔══╝ ██╔══██║██║╚██╔╝██║");
        System.out.println(" ███████║ ██║ ███████╗██║ ██║██║ ╚═╝ ██║");
        System.out.println(" ╚══════╝ ╚═╝ ╚══════╝╚═╝ ╚═╝╚═╝ ╚═╝");
        System.out.println(RESET);
        System.out.println(GRAY + " Biblioteca de Jogos Steam v1.0" + RESET);
        System.out.println();
    }

    public static void printSectionHeader(String title) {
        int width = 60;
        String line = "─".repeat(width);
        System.out.println(CYAN + "\n ┌" + line + "┐");
        int pad = (width - title.length()) / 2;
        System.out.printf(" │%" + pad + "s%s%" + (width - pad - title.length()) + "s│%n",
            "", BOLD + title + RESET + CYAN, "");
        System.out.println(" └" + line + "┘" + RESET);
    }

    public static void printMenuOption(String key, String label) {
        System.out.printf(" %s[%s]%s %s%n", YELLOW, key, RESET, label);
    }

    public static void printSuccess(String msg) {
        System.out.println(GREEN + " ✔ " + msg + RESET);
    }

    public static void printError(String msg) {
        System.out.println(RED + " ✘ " + msg + RESET);
    }

    public static void printInfo(String msg) {
        System.out.println(BLUE + " ℹ " + msg + RESET);
    }

    public static void printDivider() {
        System.out.println(GRAY + " " + "─".repeat(60) + RESET);
    }

    // ── Game Card ────────────────────────────────────────────────────────────
    public static void printGameCard(int index, Game game, boolean inLibrary) {
        String fav = inLibrary ? YELLOW + " ★ NA BIBLIOTECA" + RESET : "";
        System.out.printf("%n %s%d.%s %s%s%s%s%n",
            CYAN, index, RESET,
            BOLD, game.getName(), RESET,
            fav);
        System.out.printf(" %sGêneros:%s %s%n",
            GRAY, RESET, game.getGenres() != null ? game.getGenres() : "N/A");
        System.out.printf(" %sAvaliação:%s %s %s%.0f%%%s (%s avaliações)%n",
            GRAY, RESET,
            game.getScoreBar(),
            GREEN, game.getPositiveRatio() * 100, RESET,
            formatNumber(game.getTotalReviews()));
        if (game.getShortDescription() != null && !game.getShortDescription().isBlank()) {
            System.out.printf(" %s%s%s%n", GRAY, game.getShortDescription(), RESET);
        }
    }

    public static void printGamesPage(List<Game> games, int userId,
                                       GameService service,
                                       int page, int pageSize) {
        int start = page * pageSize;
        int end = Math.min(start + pageSize, games.size());
        for (int i = start; i < end; i++) {
            Game g = games.get(i);
            printGameCard(i + 1, g, service.isInLibrary(userId, g.getAppId()));
        }
        System.out.printf("%n %sExibindo %d–%d de %d jogos%s%n",
            GRAY, start + 1, end, games.size(), RESET);
    }

    // ── Misc ─────────────────────────────────────────────────────────────────
    public static String prompt(String label) {
        System.out.print(" " + YELLOW + label + RESET + " ");
        return System.console() != null
            ? System.console().readLine()
            : new java.util.Scanner(System.in).nextLine();
    }

    public static String promptPassword(String label) {
        if (System.console() != null) {
            char[] pwd = System.console().readPassword(" " + YELLOW + label + RESET + " ");
            return new String(pwd);
        }
        return prompt(label); // fallback (IDE)
    }

    private static String formatNumber(int n) {
        if (n >= 1_000_000) return String.format("%.1fM", n / 1_000_000.0);
        if (n >= 1_000) return String.format("%.1fk", n / 1_000.0);
        return String.valueOf(n);
    }
}