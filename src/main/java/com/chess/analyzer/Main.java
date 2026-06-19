package com.chess.analyzer;

import com.chess.analyzer.dao.DatabaseConnection;
import com.chess.analyzer.service.EngineService;
import com.chess.analyzer.dao.SchemaManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class Main extends Application {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    private static EngineService engineService;
    private static Properties appProperties;
    private static SchemaManager schemaManager;
    @Override
    public void start(Stage primaryStage) {
        try {
            appProperties = loadProperties();

            logger.info("=== Chess Analyzer Application Starting ===");
            logger.info("Java Version: {}", System.getProperty("java.version"));
            logger.info("JavaFX Version: {}", System.getProperty("javafx.version"));

            // 1. Initialize SQLite Database
            initializeDatabase();

            // 2. Initialize chess engine
            String enginePath = appProperties.getProperty("engine.path", "stockfish/stockfish.exe");
            engineService = new EngineService(enginePath);
            initializeEngine();

            // 3. Load main UI
            loadMainUI(primaryStage);

            logger.info("=== Application Started Successfully ===");

        } catch (Exception e) {
            logger.error("Failed to start application", e);
            showError("Failed to start application: " + e.getMessage());
            cleanup();
        }
    }

    // Initializes SQLite database connection and creates schema
    private void initializeDatabase() {
        try {
            logger.info("Initializing SQLite database...");

            // Get database path from properties
            String dbUrl = appProperties.getProperty("db.url", "jdbc:sqlite:chess_analyzer.db");
            String dbPath = extractDbPath(dbUrl);

            logger.info("Database will be created at: {}", dbPath);

            // Check if we need to create database directory
            Path dbFilePath = Paths.get(dbPath);
            if (dbFilePath.getParent() != null) {
                Files.createDirectories(dbFilePath.getParent());
                logger.info("Database directory created/verified");
            }

            // Initialize database connection (will create file and schema)
            DatabaseConnection dbConnection = DatabaseConnection.getInstance();

            // Test connection
            if (!dbConnection.testConnection()) {
                throw new RuntimeException("Database connection test failed");
            }

            // Initialize schema manager and export schema
            schemaManager = new SchemaManager();

            // Export schema to SQL file for backup/reference
            schemaManager.exportSchemaToFile("database_schema.sql");

            // Print database info
            schemaManager.printDatabaseInfo();

            logger.info("Database initialized successfully");

        } catch (Exception e) {
            logger.error("Failed to initialize database", e);
            throw new RuntimeException("Database initialization failed. Please check file permissions.", e);
        }
    }

    // Extracts file path from JDBC SQLite URL
    private String extractDbPath(String jdbcUrl) {
        if (jdbcUrl.startsWith("jdbc:sqlite:")) {
            return jdbcUrl.substring("jdbc:sqlite:".length());
        }
        return "chess_analyzer.db"; // default
    }

    // Initializes Stockfish chess engine and verifies it's ready
    private void initializeEngine() {
        try {
            logger.info("Initializing chess engine...");

            String enginePath = appProperties.getProperty("engine.path", "stockfish/stockfish.exe");

            // Create engine service - settings will be applied in startEngine()
            engineService = new EngineService(enginePath);
            engineService.startEngine();

            // Test engine
            if (!engineService.isReady()) {
                throw new RuntimeException("Chess engine failed to start");
            }

            logger.info("Chess engine started successfully");

        } catch (Exception e) {
            logger.error("Failed to initialize chess engine", e);

            // Provide helpful error messages
            if (e.getMessage() != null && e.getMessage().contains("Cannot run program")) {
                throw new RuntimeException(
                        "Stockfish engine not found at: " + appProperties.getProperty("engine.path") +
                                "\nPlease ensure Stockfish is installed and the path is correct in application.properties",
                        e
                );
            } else {
                throw new RuntimeException("Chess engine initialization failed: " + e.getMessage(), e);
            }
        }
    }

    // Loads main JavaFX UI from FXML file
    private void loadMainUI(Stage primaryStage) throws IOException {
        logger.info("Loading main UI...");

        // Load main view
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        Parent root = loader.load();

        // Create scene WITHOUT fixed dimensions - let it fill the window
        Scene scene = new Scene(root); // Removed width/height parameters

        // Load CSS
        loadStylesheets(scene);

        // Configure primary stage
        configurePrimaryStage(primaryStage, scene);

        // Add application icon
        loadApplicationIcon(primaryStage);

        // Set close handler
        primaryStage.setOnCloseRequest(e -> {
            e.consume();
            showExitConfirmation(primaryStage);
        });

        // Show stage
        primaryStage.show();
        logger.info("Main UI loaded successfully");
    }

    // Loads CSS stylesheets for the application
    private void loadStylesheets(Scene scene) {
        try {
            var cssUrl = getClass().getResource("/css/styles.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
                logger.info("Styles loaded successfully");
            } else {
                logger.warn("Could not find styles.css");
            }

            // Load additional styles if available
            var darkCssUrl = getClass().getResource("/css/dark-theme.css");
            if (darkCssUrl != null) {
                scene.getStylesheets().add(darkCssUrl.toExternalForm());
                logger.info("Dark theme loaded");
            }
        } catch (Exception e) {
            logger.warn("Error loading stylesheets: {}", e.getMessage());
        }
    }

    // Configures primary stage dimensions and properties
    private void configurePrimaryStage(Stage primaryStage, Scene scene) {
        String appName = appProperties.getProperty("app.name", "Chess Game Analyzer");
        String appVersion = appProperties.getProperty("app.version", "1.0.0");

        primaryStage.setTitle(appName + " v" + appVersion);
        primaryStage.setScene(scene);

        // Remove fixed width/height and let it be determined by the content
        // Scene scene = new Scene(root); // Remove width/height parameters

        // Get screen dimensions
        Screen screen = Screen.getPrimary();
        Rectangle2D bounds = screen.getVisualBounds();

        logger.info("Screen resolution: {}x{}",
                (int)bounds.getWidth(), (int)bounds.getHeight());

        // Set the stage to start maximized (full window)
        primaryStage.setMaximized(true);

        // Optionally, you can also set the initial position
        primaryStage.setX(bounds.getMinX());
        primaryStage.setY(bounds.getMinY());

        // Set minimum size (so it doesn't get too small)
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);

        // Allow window resizing
        primaryStage.setResizable(true);

        logger.info("Stage configured: {} v{} (Maximized: true)", appName, appVersion);
    }

    // Attempts to load and set application icon from resources
    private void loadApplicationIcon(Stage stage) {
        try {
            // Try multiple possible icon locations
            String[] iconPaths = {
                    "/images/icon.png",
                    "/images/chess-icon.png",
                    "/images/app-icon.png",
                    "/images/logo.png"
            };

            for (String path : iconPaths) {
                InputStream iconStream = getClass().getResourceAsStream(path);
                if (iconStream != null) {
                    Image icon = new Image(iconStream);
                    stage.getIcons().add(icon);
                    logger.info("Application icon loaded from: {}", path);
                    iconStream.close();
                    return;
                }
            }

            logger.warn("No application icon found in resources");

        } catch (Exception e) {
            logger.warn("Could not load application icon: {}", e.getMessage());
        }
    }

    // Loads application properties from configuration files
    private Properties loadProperties() throws IOException {
        Properties props = new Properties();

        logger.info("Loading application properties...");

        // Load database properties first
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("config/database.properties")) {
            if (input != null) {
                props.load(input);
                logger.info("Database properties loaded");

                // Log database configuration (without password)
                String dbUrl = props.getProperty("db.url");
                String dbDriver = props.getProperty("db.driver");
                logger.info("Database: {} ({})",
                        dbUrl != null ? dbUrl : "Not specified",
                        dbDriver != null ? dbDriver : "Not specified");
            } else {
                logger.warn("database.properties not found, using defaults");
            }
        }

        // Load application properties
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (input != null) {
                props.load(input);
                logger.info("Application properties loaded");
            }
        }

        // Set defaults if not present
        setDefaultProperties(props);

        return props;
    }

    // Sets default property values if not specified in config files
    private void setDefaultProperties(Properties props) {
        props.putIfAbsent("app.name", "Chess Game Analyzer");
        props.putIfAbsent("app.version", "1.0.0");
        props.putIfAbsent("app.startMaximized", "false");

        props.putIfAbsent("engine.path", "stockfish/stockfish.exe");
        props.putIfAbsent("engine.threads", "4");
        props.putIfAbsent("engine.hash", "256");
        props.putIfAbsent("engine.depth", "18");
        props.putIfAbsent("engine.movetime", "1000");

        props.putIfAbsent("analysis.multithread", "true");
        props.putIfAbsent("analysis.max_concurrent", "4");

        // SQLite defaults if not specified
        props.putIfAbsent("db.driver", "org.sqlite.JDBC");
        props.putIfAbsent("db.url", "jdbc:sqlite:chess_analyzer.db");

        logger.info("Default properties set");
    }

    // Shows exit confirmation dialog before closing application
    private void showExitConfirmation(Stage primaryStage) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Exit Confirmation");
        alert.setHeaderText("Exit Chess Analyzer?");
        alert.setContentText("Are you sure you want to exit? All unsaved data will be lost.");

        // Set icon for dialog
        Stage alertStage = (Stage) alert.getDialogPane().getScene().getWindow();
        loadApplicationIcon(alertStage);

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                cleanup();
                primaryStage.close();
            }
        });
    }

    // Displays error dialog to the user
    private void showError(String message) {
        Platform.runLater(() -> {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText("Application Error");
            alert.setContentText(message);

            // Set icon for error dialog too
            Stage alertStage = (Stage) alert.getDialogPane().getScene().getWindow();
            loadApplicationIcon(alertStage);

            alert.showAndWait();
        });
    }

    // Performs cleanup operations before application shutdown
    private void cleanup() {
        logger.info("Shutting down application...");

        // 1. Stop chess engine
        if (engineService != null) {
            try {
                engineService.stopEngine();
                logger.info("Chess engine stopped successfully");
            } catch (Exception e) {
                logger.error("Error stopping chess engine", e);
            }
        }

        // 2. Close database connections
        try {
            DatabaseConnection.getInstance().close();
            logger.info("Database connections closed");
        } catch (Exception e) {
            logger.error("Error closing database connections", e);
        }

        // 3. Backup database (optional - could be moved to a separate thread)
        try {
            backupDatabase();
        } catch (Exception e) {
            logger.warn("Could not backup database: {}", e.getMessage());
        }

        // 4. Force exit
        Platform.exit();
        System.exit(0);
    }

    // Creates backup of SQLite database using VACUUM INTO command
    private void backupDatabase() {
        try {
            String dbPath = extractDbPath(appProperties.getProperty("db.url", "jdbc:sqlite:chess_analyzer.db"));
            String backupPath = dbPath + ".backup";

            // Create backup using SQLite's VACUUM INTO (SQLite 3.27+)
            try (var conn = DatabaseConnection.getInstance().getConnection();
                 var stmt = conn.createStatement()) {
                stmt.execute("VACUUM INTO '" + backupPath + "'");
                logger.info("Database backed up to: {}", backupPath);
            }
        } catch (Exception e) {
            // Silent fail for backup - don't prevent shutdown
            logger.debug("Backup failed: {}", e.getMessage());
        }
    }

    // Gets the global engine service instance
    public static EngineService getEngineService() {
        return engineService;
    }

    // Gets the application properties
    public static Properties getAppProperties() {
        return appProperties;
    }

    // Gets the schema manager instance
    public static SchemaManager getSchemaManager() {
        return schemaManager;
    }

    // Application entry point
    public static void main(String[] args) {
        // Log startup info
        logger.info("=== Chess Analyzer Application ===");
        logger.info("Starting application with arguments: {}", String.join(" ", args));

        // Launch JavaFX application
        launch(args);
    }
}