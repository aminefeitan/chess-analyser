package com.chess.analyzer.dao;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

// Singleton class managing SQLite database connections using HikariCP connection pool
public class DatabaseConnection {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnection.class);
    
    // Singleton instance
    private static DatabaseConnection instance;
    
    // HikariCP connection pool
    private HikariDataSource dataSource;
    
    // Path to SQLite database file
    private String dbPath;

    // Private constructor initializes HikariCP connection pool and database schema
    private DatabaseConnection() {
        try {
            Properties props = loadProperties();
            HikariConfig config = new HikariConfig();

            // Extract database path from URL
            String url = props.getProperty("db.url");
            this.dbPath = extractDbPath(url);

            config.setJdbcUrl(url);
            config.setDriverClassName(props.getProperty("db.driver"));

            config.setConnectionTimeout(Long.parseLong(props.getProperty("hikari.connectionTimeout", "30000")));
            config.setIdleTimeout(Long.parseLong(props.getProperty("hikari.idleTimeout", "600000")));
            config.setMaxLifetime(Long.parseLong(props.getProperty("hikari.maxLifetime", "1800000")));
            config.setMaximumPoolSize(Integer.parseInt(props.getProperty("hikari.maximumPoolSize", "5")));
            config.setMinimumIdle(Integer.parseInt(props.getProperty("hikari.minimumIdle", "2")));
            config.setPoolName(props.getProperty("hikari.poolName", "ChessAnalyzerPool"));

            // SQLite-specific optimizations
            config.addDataSourceProperty("foreign_keys", "true");
            config.addDataSourceProperty("journal_mode", "WAL");
            config.addDataSourceProperty("synchronous", "NORMAL");
            config.addDataSourceProperty("cache_size", "-2000");

            dataSource = new HikariDataSource(config);

            // Create database file and schema if it doesn't exist
            initializeDatabase();

            logger.info("SQLite database initialized at: {}", dbPath);

        } catch (Exception e) {
            logger.error("Failed to initialize database connection pool", e);
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    // Extracts the database file path from JDBC URL
    private String extractDbPath(String jdbcUrl) {
        // jdbc:sqlite:chess_analyzer.db or jdbc:sqlite:/path/to/chess_analyzer.db
        if (jdbcUrl.startsWith("jdbc:sqlite:")) {
            return jdbcUrl.substring("jdbc:sqlite:".length());
        }
        return "chess_analyzer.db"; // default
    }

    // Initializes database by enabling foreign keys and creating schema
    private void initializeDatabase() throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            // Enable foreign keys
            conn.createStatement().execute("PRAGMA foreign_keys = ON");

            // Create tables
            createTables(conn);

            logger.info("Database schema initialized successfully");
        }
    }

    // Creates all database tables and indexes from schema definition
    private void createTables(Connection conn) throws SQLException {
        // Execute the complete schema from your SQL file
        String schema = getCompleteSchema();

        try (Statement stmt = conn.createStatement()) {
            // Split by semicolons and execute each statement
            String[] statements = schema.split(";");
            for (String statement : statements) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        }
    }

    // Returns the complete database schema as SQL text
    private String getCompleteSchema() {
        return """
            -- Chess Analyzer SQLite Database Schema
            
            -- Games table
            CREATE TABLE IF NOT EXISTS games (
                game_id INTEGER PRIMARY KEY AUTOINCREMENT,
                white_player TEXT NOT NULL,
                black_player TEXT NOT NULL,
                white_rating INTEGER,
                black_rating INTEGER,
                result TEXT,
                event TEXT,
                site TEXT,
                game_date TEXT,
                pgn_text TEXT NOT NULL,
                white_accuracy REAL,
                black_accuracy REAL,
                estimated_white_rating INTEGER,
                estimated_black_rating INTEGER,
                total_moves INTEGER,
                opening_name TEXT,
                eco_code TEXT,
                time_control TEXT,
                analysis_date TEXT DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_white_player ON games(white_player);
            CREATE INDEX IF NOT EXISTS idx_black_player ON games(black_player);
            CREATE INDEX IF NOT EXISTS idx_game_date ON games(game_date);
            
            -- Moves table
            CREATE TABLE IF NOT EXISTS moves (
                move_id INTEGER PRIMARY KEY AUTOINCREMENT,
                game_id INTEGER NOT NULL,
                move_number INTEGER NOT NULL,
                player_color TEXT NOT NULL CHECK(player_color IN ('white', 'black')),
                move_notation TEXT NOT NULL,
                fen_before TEXT,
                fen_after TEXT,
                evaluation_before REAL,
                evaluation_after REAL,
                best_move TEXT,
                move_classification TEXT,
                centipawn_loss INTEGER,
                time_spent INTEGER,
                is_capture INTEGER DEFAULT 0,
                is_check INTEGER DEFAULT 0,
                is_castle INTEGER DEFAULT 0,
                FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE
            );
            
            CREATE INDEX IF NOT EXISTS idx_game_move ON moves(game_id, move_number);
            CREATE INDEX IF NOT EXISTS idx_classification ON moves(move_classification);
            
            -- Player statistics table
            CREATE TABLE IF NOT EXISTS player_statistics (
                stat_id INTEGER PRIMARY KEY AUTOINCREMENT,
                player_name TEXT UNIQUE NOT NULL,
                total_games INTEGER DEFAULT 0,
                wins INTEGER DEFAULT 0,
                losses INTEGER DEFAULT 0,
                draws INTEGER DEFAULT 0,
                avg_accuracy REAL,
                avg_centipawn_loss REAL,
                brilliant_moves INTEGER DEFAULT 0,
                great_moves INTEGER DEFAULT 0,
                best_moves INTEGER DEFAULT 0,
                excellent_moves INTEGER DEFAULT 0,
                good_moves INTEGER DEFAULT 0,
                inaccuracies INTEGER DEFAULT 0,
                mistakes INTEGER DEFAULT 0,
                blunders INTEGER DEFAULT 0,
                avg_estimated_rating INTEGER,
                highest_accuracy REAL,
                lowest_accuracy REAL,
                last_updated TEXT DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_player_name ON player_statistics(player_name);
            """;
    }
    private Properties loadProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("config/database.properties")) {
            if (input == null) {
                throw new IOException("Unable to find database.properties");
            }
            props.load(input);
        }
        return props;
    }
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            logger.info("Database connection pool closed");
        }
    }
    public boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            logger.error("Connection test failed", e);
            return false;
        }
    }
    public String getDatabasePath() {
        return this.dbPath;
    }
}