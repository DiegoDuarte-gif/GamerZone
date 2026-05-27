package com.trabalhomontanha.gamerzone.service;

import com.trabalhomontanha.gamerzone.client.SteamApiClient;
import com.trabalhomontanha.gamerzone.dao.GameDAO;
import com.trabalhomontanha.gamerzone.model.Game;
import com.trabalhomontanha.gamerzone.model.GameRecommendation;
import java.util.List;

public class GameService {
    private static final int MIN_REVIEWS_TO_SYNC = 50;
    private static final double MIN_POSITIVE_RATIO_TO_SYNC = 0.50;

    private final GameDAO gameDAO = new GameDAO();
    private final SteamApiClient steamApi = new SteamApiClient();

    public List<Game> getAllGames() { return gameDAO.getAllGames(); }
    public List<Game> searchGames(String term) { return gameDAO.searchGames(term); }
    public int countGames() { return gameDAO.countGames(); }

    public void syncGamesFromSteam(int targetCount) {
        System.out.println("\nBuscando jogos na Steam API...");
        int catalogSize = steamApi.countPopularAppIds();
        int startIndex = gameDAO.getNextPopularSyncIndex();

        if (startIndex >= catalogSize) {
            System.out.println("Catalogo curado ja foi todo verificado.");
            System.out.println("Total de jogos no banco: " + gameDAO.countGames());
            return;
        }

        int maxAttempts = Math.min(Math.max(targetCount * 5, 25), catalogSize - startIndex);
        List<Integer> ids = steamApi.fetchPopularAppIds(startIndex, maxAttempts);
        int fetched = 0;
        int tried = 0;
        int currentIndex = startIndex;

        if (ids.isEmpty()) {
            System.out.println("Nenhum jogo restante no catalogo curado.");
            return;
        }

        System.out.printf("Lote curado: posicao %d de %d.%n", startIndex + 1, catalogSize);
        for (int id : ids) {
            if (fetched >= targetCount) break;
            tried++;
            currentIndex++;

            if (!gameDAO.existsGame(id)) {
                Game game = steamApi.fetchGameDetail(id);
                if (shouldSync(game)) {
                    gameDAO.upsertGame(game);
                    fetched++;
                    printProgress(fetched, targetCount);
                }
                sleepQuietly(200);
            }

            gameDAO.updateNextPopularSyncIndex(currentIndex);
        }

        System.out.printf(
            "%n%d jogos novos sincronizados (%d apps verificados). Proxima posicao: %d/%d.%n",
            fetched,
            tried,
            Math.min(currentIndex, catalogSize),
            catalogSize
        );

        if (currentIndex >= catalogSize) {
            System.out.println("Catalogo curado completo. Voce ja verificou todos os jogos da lista.");
        }
    }

    public boolean favoriteGame(int userId, int appId) { return gameDAO.addToLibrary(userId, appId); }
    public boolean unfavoriteGame(int userId, int appId) { return gameDAO.removeFromLibrary(userId, appId); }
    public boolean isInLibrary(int userId, int appId) { return gameDAO.isInLibrary(userId, appId); }
    public List<Game> getLibrary(int userId) { return gameDAO.getLibrary(userId); }
    public List<GameRecommendation> getRecommendations(int userId) { return gameDAO.getRecommendations(userId, 10); }

    private boolean shouldSync(Game game) {
        return game != null
            && game.getTotalReviews() >= MIN_REVIEWS_TO_SYNC
            && game.getPositiveRatio() >= MIN_POSITIVE_RATIO_TO_SYNC;
    }

    private void printProgress(int current, int total) {
        int pct = (int) ((double) current / total * 100);
        int filled = pct / 5;
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < 20; i++) bar.append(i < filled ? "#" : ".");
        bar.append(String.format("] %d/%d (%d%%)", current, total, pct));
        System.out.print("\r" + bar);
        System.out.flush();
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
