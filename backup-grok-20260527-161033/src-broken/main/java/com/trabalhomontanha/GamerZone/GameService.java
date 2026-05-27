package com.trabalhomontanha.gamerzone.service;

import      .gamerzone.client.SteamApiClient;
import com.trabalhomontanha.gamerzone.dao.GameDAO;
import com.trabalhomontanha.gamerzone.model.Game;
import java.util.List;

public class GameService {
    
    private final GameDAO gameDAO = new GameDAO();
    private final SteamApiClient steamApi = new SteamApiClient();

    // ── Catalogue ────────────────────────────────────────────────────────────
    public List<Game> getAllGames() {
        return gameDAO.getAllGames();
    }

    public List<Game> searchGames(String term) {
        return gameDAO.searchGames(term);
    }

    public int countGames() {
        return gameDAO.countGames();
    }

    /**
     * Fetches N games from Steam API and persists them.
     */
    public void syncGamesFromSteam(int targetCount) {
        System.out.println("\n Buscando jogos na Steam API...");
        List<Integer> ids = steamApi.fetchPopularAppIds(targetCount * 15);
        int fetched = 0;
        int tried = 0;
        for (int id : ids) {
            if (fetched >= targetCount) break;
            tried++;
            Game game = steamApi.fetchGameDetail(id);
            if (game != null && game.getTotalReviews() >= 50) {
                gameDAO.upsertGame(game);
                fetched++;
                printProgress(fetched, targetCount);
            }
            // polite delay to avoid rate-limiting
            try { 
                Thread.sleep(200); 
            } catch (InterruptedException ignored) {}
        }
        System.out.printf("%n ✔ %d jogos sincronizados (de %d verificados).%n", fetched, tried);
    }

    // ── Library ──────────────────────────────────────────────────────────────
    public boolean favoriteGame(int userId, int appId) {
        return gameDAO.addToLibrary(userId, appId);
    }

    public boolean unfavoriteGame(int userId, int appId) {
        return gameDAO.removeFromLibrary(userId, appId);
    }

    public boolean isInLibrary(int userId, int appId) {
        return gameDAO.isInLibrary(userId, appId);
    }

    public List<Game> getLibrary(int userId) {
        return gameDAO.getLibrary(userId);
    }

    // ── Recommendations ──────────────────────────────────────────────────────
    public List<Game> getRecommendations(int userId) {
        return gameDAO.getRecommendations(userId, 10);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private void printProgress(int current, int total) {
        int pct = (int) ((double) current / total * 100);
        int filled = pct / 5;
        StringBuilder bar = new StringBuilder(" [");
        for (int i = 0; i < 20; i++) bar.append(i < filled ? "█" : "░");
        bar.append(String.format("] %d/%d (%d%%)", current, total, pct));
        System.out.print("\r" + bar);
        System.out.flush();
    }
}