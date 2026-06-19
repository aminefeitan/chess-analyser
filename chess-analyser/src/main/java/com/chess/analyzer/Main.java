package com.chess.analyzer;

import com.chess.analyzer.dao.DatabaseConnection;
import com.chess.analyzer.service.EngineService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Main extends Application {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    private static EngineService engineService;
    private static Properties appProperties;

    @Override
    public void start(Stage primaryStage) {
        try {
            // Load properties
            appProperties = loadProperties();

            // Initialize chess engine
            String enginePath = appProperties.getProperty("engine.path", "stockfish/stockfish.exe");
            engineService = new EngineService(enginePath);
            engineService.startEngine();

            // Test database connection
            if (!DatabaseConnection.getInstance().testConnection()) {
                showError("Database connection failed. Please check configuration.");
                return;
            }

            // Load main view
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 1200, 800);
            var cssUrl = getClass().getResource("/css/styles.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            } else {
                logger.warn("Could not find styles.css");
            }

            primaryStage.setTitle("Chess Game Analyzer");
            primaryStage.setScene(scene);
            primaryStage.setOnCloseRequest(e -> cleanup());
            primaryStage.show();

            logger.info("Application started successfully");

        } catch (Exception e) {
            logger.error("Failed to start application", e);
            showError("Failed to start application: " + e.getMessage());
        }
    }

    private Properties loadProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("config/database.properties")) {
            if (input != null) {
                props.load(input);
            }
        }
        return props;
    }

    private void showError(String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void cleanup() {
        logger.info("Shutting down application...");

        if (engineService != null) {
            engineService.stopEngine();
        }

        DatabaseConnection.getInstance().close();

        Platform.exit();
        System.exit(0);
    }

    public static EngineService getEngineService() {
        return engineService;
    }

    public static Properties getAppProperties() {
        return appProperties;
    }

    public static void main(String[] args) {
        launch(args);
    }
}