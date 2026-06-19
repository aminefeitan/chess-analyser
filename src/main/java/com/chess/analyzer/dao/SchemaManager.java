package com.chess.analyzer.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Utility class for managing and exporting database schema
public class SchemaManager {
    private static final Logger logger = LoggerFactory.getLogger(SchemaManager.class);
    
    // Database connection instance
    private final DatabaseConnection dbConnection;

    // Constructs SchemaManager with database connection instance
    public SchemaManager() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    // Exports the current database schema to an SQL file
    public void exportSchemaToFile(String filePath) throws IOException, SQLException {
        StringBuilder schema = new StringBuilder();

        try (Connection conn = dbConnection.getConnection()) {
            // Get all tables
            String tablesQuery = """
                SELECT name, sql 
                FROM sqlite_master 
                WHERE type IN ('table', 'view') 
                AND name NOT LIKE 'sqlite_%'
                ORDER BY type DESC, name
                """;

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(tablesQuery)) {

                schema.append("-- Chess Analyzer Database Schema\n");
                schema.append("-- Generated on: ").append(java.time.LocalDateTime.now()).append("\n\n");

                while (rs.next()) {
                    String name = rs.getString("name");
                    String sql = rs.getString("sql");

                    schema.append("-- ").append(name).append("\n");
                    schema.append(sql).append(";\n\n");
                }
            }

            // Get indexes
            schema.append("-- Indexes\n");
            String indexesQuery = """
                SELECT name, sql 
                FROM sqlite_master 
                WHERE type = 'index' 
                AND name NOT LIKE 'sqlite_%'
                ORDER BY name
                """;

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(indexesQuery)) {

                while (rs.next()) {
                    String sql = rs.getString("sql");
                    if (sql != null) {
                        schema.append(sql).append(";\n");
                    }
                }
            }
        }

        // Write to file
        Path path = Paths.get(filePath);
        Files.writeString(path, schema.toString());
        logger.info("Database schema exported to: {}", filePath);
    }

    // Prints database information to logs
    public void printDatabaseInfo() throws SQLException {
        try (Connection conn = dbConnection.getConnection()) {
            logger.info("=== Database Information ===");
            logger.info("Database Path: {}", dbConnection.getDatabasePath());

            // Count tables
            String tableQuery = "SELECT COUNT(*) as count FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(tableQuery)) {
                if (rs.next()) {
                    logger.info("Number of tables: {}", rs.getInt("count"));
                }
            }

            // Count records in main tables
            String[] tables = {"games", "moves", "player_statistics"};
            for (String table : tables) {
                try {
                    String countQuery = "SELECT COUNT(*) as count FROM " + table;
                    try (Statement stmt = conn.createStatement();
                         ResultSet rs = stmt.executeQuery(countQuery)) {
                        if (rs.next()) {
                            logger.info("Records in {}: {}", table, rs.getInt("count"));
                        }
                    }
                } catch (SQLException e) {
                    logger.warn("Table {} does not exist yet", table);
                }
            }
        }
    }
}