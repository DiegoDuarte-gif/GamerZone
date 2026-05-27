package com.trabalhomontanha.gamerzone.dao;

import com.trabalhomontanha.gamerzone.model.Game;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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

    public List<Game> getRecommendations(int userId, int limit) {
        List<Game> library = getLibrary(userId);
        if (library.isEmpty()) return getTopRatedGames(limit);

        Set<String> genres = new HashSet<>();
        for (Game game : library) {
            if (game.getGenres() == null) continue;
            for (String genre : game.getGenres().split(",")) {
                genres.add(genre.trim().toLowerCase());
            }
        }

        List<Game> recommendations = new ArrayList<>();
        for (Game game : getAllGames()) {
            if (isInLibrary(userId, game.getAppId()) || game.getGenres() == null) continue;
            for (String genre : game.getGenres().split(",")) {
                if (genres.contains(genre.trim().toLowerCase())) {
                    recommendations.add(game);
                    break;
                }
            }
            if (recommendations.size() >= limit) break;
        }
        return recommendations.isEmpty() ? getTopRatedGames(limit) : recommendations;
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
}
