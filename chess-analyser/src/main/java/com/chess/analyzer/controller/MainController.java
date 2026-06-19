package com.chess.analyzer.controller;

import com.chess.analyzer.Main;
import com.chess.analyzer.dao.GameDAO;
import com.chess.analyzer.model.Game;
import com.chess.analyzer.service.AnalysisService;
import com.chess.analyzer.service.EngineService;
import com.chess.analyzer.service.PGNParser;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class MainController {
    private static final Logger logger = LoggerFactory.getLogger(MainController.class);

    @FXML
    private BorderPane mainPane;

    @FXML
    private TextArea pgnTextArea;

    @FXML
    private Button analyzeButton;

    @FXML
    private Button loadHistoryButton;

    @FXML
    private ProgressBar analysisProgress;

    @FXML
    private Label statusLabel;

    @FXML
    private Label whitePlayerLabel;

    @FXML
    private Label blackPlayerLabel;

    private PGNParser pgnParser;
    private GameDAO gameDAO;
    private AnalysisService analysisService;

    @FXML
    public void initialize() {
        pgnParser = new PGNParser();
        gameDAO = new GameDAO();
        analysisService = new AnalysisService(Main.getEngineService());

        analysisProgress.setVisible(false);
        statusLabel.setText("Ready");

        // Set sample PGN
        pgnTextArea.setPromptText(
                "Paste your PGN here...\n\n" +
                        "Example:\n" +
                        "[Event \"Casual Game\"]\n" +
                        "[White \"Player1\"]\n" +
                        "[Black \"Player2\"]\n" +
                        "[Result \"1-0\"]\n\n" +
                        "1. e4 e5 2. Nf3 Nc6 3. Bb5..."
        );
    }

    @FXML
    private void handleAnalyze() {
        String pgnText = pgnTextArea.getText().trim();

        if (pgnText.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No PGN", "Please paste a PGN to analyze.");
            return;
        }

        // Validate PGN
        if (!pgnParser.validatePGN(pgnText)) {
            showAlert(Alert.AlertType.ERROR, "Invalid PGN",
                    "The provided PGN is not valid. Please check the format.");
            return;
        }

        analyzeButton.setDisable(true);
        analysisProgress.setVisible(true);
        analysisProgress.setProgress(0);
        statusLabel.setText("Parsing PGN...");

        Task<Game> analysisTask = new Task<>() {
            @Override
            protected Game call() throws Exception {
                // Parse PGN
                updateMessage("Parsing PGN...");
                Game game = pgnParser.parsePGN(pgnText);

                // Save game first to get ID
                updateMessage("Saving game...");
                int gameId = gameDAO.saveGame(game);
                game.setGameId(gameId);

                // Analyze game
                updateMessage("Analyzing moves...");
                analysisService.analyzeGame(game, progress -> {
                    updateProgress(progress, 100);
                    updateMessage("Analyzing... " + progress + "%");
                });

                // Save analyzed moves
                updateMessage("Saving analysis...");
                gameDAO.saveMoves(game.getMoves());

                // Update player statistics
                updateMessage("Updating statistics...");
                gameDAO.updatePlayerStatistics(game.getWhitePlayer(), game, true);
                gameDAO.updatePlayerStatistics(game.getBlackPlayer(), game, false);

                return game;
            }

            @Override
            protected void succeeded() {
                Game game = getValue();
                statusLabel.setText("Analysis complete!");
                analysisProgress.setVisible(false);
                analyzeButton.setDisable(false);

                showAlert(Alert.AlertType.INFORMATION, "Analysis Complete",
                        String.format("Game analyzed successfully!\n\n" +
                                        "White: %s - Accuracy: %.1f%% (Rating: ~%d)\n" +
                                        "Black: %s - Accuracy: %.1f%% (Rating: ~%d)",
                                game.getWhitePlayer(), game.getWhiteAccuracy(), game.getEstimatedWhiteRating(),
                                game.getBlackPlayer(), game.getBlackAccuracy(), game.getEstimatedBlackRating()));

                // Open analysis view
                openAnalysisView(game);
            }

            @Override
            protected void failed() {
                Throwable error = getException();
                logger.error("Analysis failed", error);
                statusLabel.setText("Analysis failed");
                analysisProgress.setVisible(false);
                analyzeButton.setDisable(false);
                showAlert(Alert.AlertType.ERROR, "Analysis Failed",
                        "Failed to analyze game: " + error.getMessage());
            }
        };

        analysisTask.messageProperty().addListener((obs, oldMsg, newMsg) -> {
            Platform.runLater(() -> statusLabel.setText(newMsg));
        });

        new Thread(analysisTask).start();
    }

    @FXML
    private void handleLoadHistory() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/history.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Game History");
            stage.setScene(new Scene(root, 1000, 600));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();

        } catch (IOException e) {
            logger.error("Failed to load history view", e);
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to load game history.");
        }
    }

    @FXML
    private void handleClear() {
        pgnTextArea.clear();
        whitePlayerLabel.setText("");
        blackPlayerLabel.setText("");
        statusLabel.setText("Ready");
    }

    @FXML
    private void handleExit() {
        Platform.exit();
    }

    private void openAnalysisView(Game game) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/analysis.fxml"));
            Parent root = loader.load();

            AnalysisController controller = loader.getController();
            controller.setGame(game);

            Stage stage = new Stage();
            stage.setTitle("Game Analysis - " + game.getWhitePlayer() + " vs " + game.getBlackPlayer());

            Scene scene = new Scene(root, 1600, 1000);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);

            // Make window resizable
            stage.setResizable(true);
            stage.setMinWidth(1200);
            stage.setMinHeight(800);
            stage.setMaximized(false);

            stage.show();

        } catch (IOException e) {
            logger.error("Failed to open analysis view", e);
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to open analysis view.");
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}