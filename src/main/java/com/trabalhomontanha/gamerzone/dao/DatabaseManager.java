package com.trabalhomontanha.gamerzone.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:steamapp.db";
    private static Connection connection;

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
        }
        return connection;
    }

    public static void initializeDatabase() {
        String createUsers = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE,
                password TEXT NOT NULL
            )
            """;
        String createGames = """
            CREATE TABLE IF NOT EXISTS games (
                app_id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                genres TEXT,
                positive_ratio REAL DEFAULT 0,
                total_reviews INTEGER DEFAULT 0,
                short_description TEXT
            )
            """;
        String createLibrary = """
            CREATE TABLE IF NOT EXISTS library (
                user_id INTEGER NOT NULL,
                app_id INTEGER NOT NULL,
                PRIMARY KEY (user_id, app_id),
                FOREIGN KEY (user_id) REFERENCES users(id),
                FOREIGN KEY (app_id) REFERENCES games(app_id)
            )
            """;
        String createSyncState = """
            CREATE TABLE IF NOT EXISTS sync_state (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                next_popular_index INTEGER NOT NULL DEFAULT 0,
                updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """;

        try (Statement statement = getConnection().createStatement()) {
            statement.execute(createUsers);
            statement.execute(createGames);
            statement.execute(createLibrary);
            statement.execute(createSyncState);
            statement.execute("""
                INSERT OR IGNORE INTO sync_state (id, next_popular_index)
                VALUES (1, 0)
                """);
        } catch (SQLException e) {
            System.err.println("Erro ao inicializar banco de dados: " + e.getMessage());
        }
    }

    public static void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
        }
    }
}
