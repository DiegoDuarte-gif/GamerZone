package com.trabalhomontanha.gamerzone.dao;

import com.trabalhomontanha.gamerzone.model.Game;
import com.trabalhomontanha.gamerzone.model.GameRecommendation;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GameDAO {
    public void upsertGame(Game game) {
        String sql = """
            INSERT INTO games (app_id, name, genres, positive_ratio, total_reviews, short_description)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(app_id) DO UPDATE SET
                name = excluded.name,
                genres = excluded.genres,
                positive_ratio = excluded.positive_ratio,
                total_reviews = excluded.total_reviews,
                short_description = excluded.short_description
            """;
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, game.getAppId());
            statement.setString(2, game.getName());
            statement.setString(3, game.getGenres());
            statement.setDouble(4, game.getPositiveRatio());
            statement.setInt(5, game.getTotalReviews());
            statement.setString(6, game.getShortDescription());
            statement.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao salvar jogo: " + e.getMessage());
        }
    }

    public List<Game> getAllGames() {
        return queryGames("SELECT * FROM games ORDER BY positive_ratio DESC, total_reviews DESC");
    }

    public List<Game> searchGames(String term) {
        String sql = "SELECT * FROM games WHERE LOWER(name) LIKE LOWER(?) ORDER BY positive_ratio DESC";
        List<Game> results = new ArrayList<>();
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setString(1, "%" + term + "%");
            ResultSet rs = statement.executeQuery();
            while (rs.next()) results.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro na busca: " + e.getMessage());
        }
        return results;
    }

    public List<Game> getTopRatedGames(int limit) {
        String sql = "SELECT * FROM games WHERE total_reviews > 100 ORDER BY positive_ratio DESC LIMIT ?";
        List<Game> results = new ArrayList<>();
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, limit);
            ResultSet rs = statement.executeQuery();
            while (rs.next()) results.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro ao buscar top games: " + e.getMessage());
        }
        return results;
    }

    public int countGames() {
        try (Statement statement = DatabaseManager.getConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM games")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ignored) {
        }
        return 0;
    }

    public boolean existsGame(int appId) {
        String sql = "SELECT 1 FROM games WHERE app_id = ?";
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, appId);
            return statement.executeQuery().next();
        } catch (SQLException e) {
            return false;
        }
    }

    public int getNextPopularSyncIndex() {
        String sql = "SELECT next_popular_index FROM sync_state WHERE id = 1";
        try (Statement statement = DatabaseManager.getConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (rs.next()) return rs.getInt("next_popular_index");
        } catch (SQLException e) {
            System.err.println("Erro ao ler estado de sincronizacao: " + e.getMessage());
        }
        return 0;
    }

    public void updateNextPopularSyncIndex(int nextIndex) {
        String sql = """
            INSERT INTO sync_state (id, next_popular_index, updated_at)
            VALUES (1, ?, CURRENT_TIMESTAMP)
            ON CONFLICT(id) DO UPDATE SET
                next_popular_index = excluded.next_popular_index,
                updated_at = CURRENT_TIMESTAMP
            """;
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, Math.max(nextIndex, 0));
            statement.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao salvar estado de sincronizacao: " + e.getMessage());
        }
    }

    public boolean addToLibrary(int userId, int appId) {
        String sql = "INSERT OR IGNORE INTO library (user_id, app_id) VALUES (?, ?)";
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, appId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao adicionar a biblioteca: " + e.getMessage());
            return false;
        }
    }

    public boolean removeFromLibrary(int userId, int appId) {
        String sql = "DELETE FROM library WHERE user_id = ? AND app_id = ?";
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, appId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao remover da biblioteca: " + e.getMessage());
            return false;
        }
    }

    public boolean isInLibrary(int userId, int appId) {
        String sql = "SELECT 1 FROM library WHERE user_id = ? AND app_id = ?";
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, appId);
            return statement.executeQuery().next();
        } catch (SQLException e) {
            return false;
        }
    }

    public List<Game> getLibrary(int userId) {
        String sql = """
            SELECT g.* FROM games g
            JOIN library l ON g.app_id = l.app_id
            WHERE l.user_id = ?
            ORDER BY g.name
            """;
        List<Game> results = new ArrayList<>();
        try (PreparedStatement statement = DatabaseManager.getConnection().prepareStatement(sql)) {
            statement.setInt(1, userId);
            ResultSet rs = statement.executeQuery();
            while (rs.next()) results.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro ao buscar biblioteca: " + e.getMessage());
        }
        return results;
    }

    public List<GameRecommendation> getRecommendations(int userId, int limit) {
        List<Game> library = getLibrary(userId);
        if (library.isEmpty()) return getFallbackRecommendations(limit);

        Map<String, Integer> genreProfile = buildGenreProfile(library);
        Map<String, Integer> keywordProfile = buildKeywordProfile(library);

        List<GameRecommendation> recommendations = new ArrayList<>();
        for (Game game : getAllGames()) {
            if (isInLibrary(userId, game.getAppId())) continue;

            Set<String> matchedGenres = findMatches(splitGenres(game.getGenres()), genreProfile.keySet());
            Set<String> matchedKeywords = findMatches(extractKeywords(game), keywordProfile.keySet());
            double score = calculateRecommendationScore(game, matchedGenres, matchedKeywords, genreProfile, keywordProfile);

            if (score <= 0) continue;
            recommendations.add(new GameRecommendation(game, score, buildReasons(game, matchedGenres, matchedKeywords)));
        }

        recommendations.sort(Comparator.comparingDouble(GameRecommendation::getScore).reversed());
        if (recommendations.isEmpty()) return getFallbackRecommendations(limit);
        return recommendations.subList(0, Math.min(limit, recommendations.size()));
    }

    private List<Game> queryGames(String sql) {
        List<Game> list = new ArrayList<>();
        try (Statement statement = DatabaseManager.getConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro na query: " + e.getMessage());
        }
        return list;
    }

    private Game mapRow(ResultSet rs) throws SQLException {
        return new Game(
            rs.getInt("app_id"),
            rs.getString("name"),
            rs.getString("genres"),
            rs.getDouble("positive_ratio"),
            rs.getInt("total_reviews"),
            rs.getString("short_description")
        );
    }

    private List<GameRecommendation> getFallbackRecommendations(int limit) {
        List<GameRecommendation> recommendations = new ArrayList<>();
        for (Game game : getTopRatedGames(limit)) {
            recommendations.add(new GameRecommendation(
                game,
                qualityScore(game),
                List.of("Biblioteca vazia: mostrando jogos populares e bem avaliados")
            ));
        }
        return recommendations;
    }

    private Map<String, Integer> buildGenreProfile(List<Game> library) {
        Map<String, Integer> profile = new HashMap<>();
        for (Game game : library) {
            for (String genre : splitGenres(game.getGenres())) {
                profile.merge(genre, 1, Integer::sum);
            }
        }
        return profile;
    }

    private Map<String, Integer> buildKeywordProfile(List<Game> library) {
        Map<String, Integer> profile = new HashMap<>();
        for (Game game : library) {
            for (String keyword : extractKeywords(game)) {
                profile.merge(keyword, 1, Integer::sum);
            }
        }
        return profile;
    }

    private double calculateRecommendationScore(
        Game game,
        Set<String> matchedGenres,
        Set<String> matchedKeywords,
        Map<String, Integer> genreProfile,
        Map<String, Integer> keywordProfile
    ) {
        double score = qualityScore(game);

        for (String genre : matchedGenres) {
            score += 35.0 + genreProfile.getOrDefault(genre, 0) * 12.0;
        }
        for (String keyword : matchedKeywords) {
            score += 4.0 + keywordProfile.getOrDefault(keyword, 0) * 2.0;
        }
        if (!matchedGenres.isEmpty() && !matchedKeywords.isEmpty()) {
            score += 12.0;
        }
        return score;
    }

    private double qualityScore(Game game) {
        double reviewWeight = Math.log10(Math.max(game.getTotalReviews(), 1)) * 3.0;
        return game.getPositiveRatio() * 25.0 + reviewWeight;
    }

    private List<String> buildReasons(Game game, Set<String> matchedGenres, Set<String> matchedKeywords) {
        List<String> reasons = new ArrayList<>();
        if (!matchedGenres.isEmpty()) {
            reasons.add("Generos em comum: " + joinTop(matchedGenres, 3));
        }
        if (!matchedKeywords.isEmpty()) {
            reasons.add("Termos parecidos: " + joinTop(matchedKeywords, 4));
        }
        if (game.getPositiveRatio() >= 0.85) {
            reasons.add("Muito bem avaliado: " + Math.round(game.getPositiveRatio() * 100) + "% positivo");
        }
        if (game.getTotalReviews() >= 100_000) {
            reasons.add("Popular: " + formatNumber(game.getTotalReviews()) + " avaliacoes");
        }
        if (reasons.isEmpty()) {
            reasons.add("Boa avaliacao geral para explorar");
        }
        return reasons;
    }

    private Set<String> findMatches(Set<String> values, Set<String> profile) {
        Set<String> matches = new LinkedHashSet<>();
        for (String value : values) {
            if (profile.contains(value)) {
                matches.add(value);
            }
        }
        return matches;
    }

    private Set<String> splitGenres(String genres) {
        Set<String> result = new LinkedHashSet<>();
        if (genres == null || genres.isBlank()) return result;

        for (String genre : genres.split(",")) {
            String normalized = normalize(genre);
            if (!normalized.isBlank()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private Set<String> extractKeywords(Game game) {
        Set<String> keywords = new LinkedHashSet<>();
        addKeywords(keywords, game.getName());
        addKeywords(keywords, game.getShortDescription());
        return keywords;
    }

    private void addKeywords(Set<String> keywords, String text) {
        if (text == null || text.isBlank()) return;

        String cleaned = text.toLowerCase()
            .replaceAll("[^a-z0-9 ]", " ");
        for (String word : cleaned.split("\\s+")) {
            if (word.length() >= 4 && !isStopWord(word)) {
                keywords.add(word);
            }
        }
    }

    private boolean isStopWord(String word) {
        return Set.of(
            "this", "that", "with", "from", "your", "into", "game", "play", "para",
            "como", "com", "uma", "dos", "das", "que", "seu", "sua", "seus", "suas",
            "jogo", "jogos", "voce", "mais", "pela", "pelo", "onde", "cada"
        ).contains(word);
    }

    private String normalize(String value) {
        return value.trim().toLowerCase();
    }

    private String joinTop(Set<String> values, int limit) {
        List<String> top = new ArrayList<>();
        int count = 0;
        for (String value : values) {
            if (count >= limit) break;
            top.add(capitalize(value));
            count++;
        }
        return String.join(", ", top);
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) return "";
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private String formatNumber(int n) {
        if (n >= 1_000_000) return String.format("%.1fM", n / 1_000_000.0);
        if (n >= 1_000) return String.format("%.1fk", n / 1_000.0);
        return String.valueOf(n);
    }
}
