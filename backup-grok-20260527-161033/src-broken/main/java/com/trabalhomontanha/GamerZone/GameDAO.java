package com.trabalhomontanha.gamerzone.dao;

import com.trabalhomontanha.gamerzone.model.Game;
import java.sql.*;
import java.util.*;

public class GameDAO {

    // ── Insert / upsert ─────────────────────────────────────────────────────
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
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, game.getAppId());
            ps.setString(2, game.getName());
            ps.setString(3, game.getGenres());
            ps.setDouble(4, game.getPositiveRatio());
            ps.setInt(5, game.getTotalReviews());
            ps.setString(6, game.getShortDescription());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao salvar jogo: " + e.getMessage());
        }
    }

    // ── Catalogue ────────────────────────────────────────────────────────────
    public List<Game> getAllGames() {
        return queryGames("SELECT * FROM games ORDER BY positive_ratio DESC, total_reviews DESC");
    }

    public List<Game> searchGames(String term) {
        String sql = "SELECT * FROM games WHERE LOWER(name) LIKE LOWER(?) ORDER BY positive_ratio DESC";
        List<Game> results = new ArrayList<>();
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, "%" + term + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) results.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro na busca: " + e.getMessage());
        }
        return results;
    }

    public List<Game> getTopRatedGames(int limit) {
        String sql = "SELECT * FROM games WHERE total_reviews > 100 ORDER BY positive_ratio DESC LIMIT ?";
        List<Game> results = new ArrayList<>();
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) results.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro ao buscar top games: " + e.getMessage());
        }
        return results;
    }

    public int countGames() {
        try (Statement st = DatabaseManager.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM games")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ignored) {}
        return 0;
    }

    // ── Library ──────────────────────────────────────────────────────────────
    public boolean addToLibrary(int userId, int appId) {
        String sql = "INSERT OR IGNORE INTO library (user_id, app_id) VALUES (?, ?)";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, appId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao favoritar: " + e.getMessage());
            return false;
        }
    }

    public boolean removeFromLibrary(int userId, int appId) {
        String sql = "DELETE FROM library WHERE user_id = ? AND app_id = ?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, appId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao remover da biblioteca: " + e.getMessage());
            return false;
        }
    }

    public boolean isInLibrary(int userId, int appId) {
        String sql = "SELECT 1 FROM library WHERE user_id = ? AND app_id = ?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, appId);
            return ps.executeQuery().next();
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
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) results.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("Erro ao buscar biblioteca: " + e.getMessage());
        }
        return results;
    }

    // ── Recommendations ──────────────────────────────────────────────────────
    public List<Game> getRecommendations(int userId, int limit) {
        List<Game> library = getLibrary(userId);
        if (library.isEmpty()) return getTopRatedGames(limit);

        Set<String> genreSet = new HashSet<>();
        for (Game g : library) {
            if (g.getGenres() != null) {
                for (String genre : g.getGenres().split(",")) {
                    genreSet.add(genre.trim().toLowerCase());
                }
            }
        }

        List<Game> all = getAllGames();
        List<Game> recommendations = new ArrayList<>();
        for (Game g : all) {
            if (isInLibrary(userId, g.getAppId())) continue;
            if (g.getGenres() == null) continue;
            for (String genre : g.getGenres().split(",")) {
                if (genreSet.contains(genre.trim().toLowerCase())) {
                    recommendations.add(g);
                    break;
                }
            }
            if (recommendations.size() >= limit) break;
        }
        if (recommendations.isEmpty()) return getTopRatedGames(limit);
        return recommendations;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private List<Game> queryGames(String sql) {
        List<Game> list = new ArrayList<>();
        try (Statement st = DatabaseManager.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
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
}