package com.chess.analyzer.controller;

import com.chess.analyzer.dao.GameDAO;
import com.chess.analyzer.model.Game;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;

public class HistoryController {
    private static final Logger logger = LoggerFactory.getLogger(HistoryController.class);

    @FXML
    private TableView<Game> historyTable;

    @FXML
    private TableColumn<Game, Integer> gameIdColumn;

    @FXML
    private TableColumn<Game, String> whitePlayerColumn;

    @FXML
    private TableColumn<Game, String> blackPlayerColumn;

    @FXML
    private TableColumn<Game, String> resultColumn;

    @FXML
    private TableColumn<Game, LocalDate> dateColumn;

    @FXML
    private TableColumn<Game, Double> whiteAccuracyColumn;

    @FXML
    private TableColumn<Game, Double> blackAccuracyColumn;

    @FXML
    private TableColumn<Game, Integer> whiteRatingColumn;

    @FXML
    private TableColumn<Game, Integer> blackRatingColumn;

    @FXML
    private TextField searchField;

    @FXML
    private Button searchButton;

    @FXML
    private Button viewButton;

    @FXML
    private Button deleteButton;

    @FXML
    private Button refreshButton;

    private GameDAO gameDAO;
    private ObservableList<Game> games;

    @FXML
    public void initialize() {
        gameDAO = new GameDAO();
        games = FXCollections.observableArrayList();

        setupTable();
        loadGames();
    }

    private void setupTable() {
        gameIdColumn.setCellValueFactory(new PropertyValueFactory<>("gameId"));
        whitePlayerColumn.setCellValueFactory(new PropertyValueFactory<>("whitePlayer"));
        blackPlayerColumn.setCellValueFactory(new PropertyValueFactory<>("blackPlayer"));
        resultColumn.setCellValueFactory(new PropertyValueFactory<>("result"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("gameDate"));
        whiteAccuracyColumn.setCellValueFactory(new PropertyValueFactory<>("whiteAccuracy"));
        blackAccuracyColumn.setCellValueFactory(new PropertyValueFactory<>("blackAccuracy"));
        whiteRatingColumn.setCellValueFactory(new PropertyValueFactory<>("estimatedWhiteRating"));
        blackRatingColumn.setCellValueFactory(new PropertyValueFactory<>("estimatedBlackRating"));

        // Format accuracy columns
        whiteAccuracyColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", item));
                }
            }
        });

        blackAccuracyColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", item));
                }
            }
        });

        historyTable.setItems(games);

        // Enable row selection
        historyTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // Double-click to view
        historyTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                handleView();
            }
        });
    }

    private void loadGames() {
        try {
            games.clear();
            games.addAll(gameDAO.getAllGames());
            logger.info("Loaded {} games", games.size());
        } catch (SQLException e) {
            logger.error("Failed to load games", e);
            showError("Failed to load game history: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();

        if (searchText.isEmpty()) {
            loadGames();
            return;
        }

        try {
            games.clear();
            games.addAll(gameDAO.searchGames(searchText));
            logger.info("Search found {} games", games.size());
        } catch (SQLException e) {
            logger.error("Search failed", e);
            showError("Search failed: " + e.getMessage());
        }
    }

    @FXML
    private void handleView() {
        Game selectedGame = historyTable.getSelectionModel().getSelectedItem();

        if (selectedGame == null) {
            showWarning("No Selection", "Please select a game to view.");
            return;
        }

        try {
            // Load full game with moves
            Game fullGame = gameDAO.getGameById(selectedGame.getGameId());
            fullGame.setMoves(gameDAO.getMovesForGame(selectedGame.getGameId()));

            // Open analysis view
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/analysis.fxml"));
            Parent root = loader.load();

            AnalysisController controller = loader.getController();
            controller.setGame(fullGame);

            Stage stage = new Stage();
            stage.setTitle("Game Analysis - " + fullGame.getWhitePlayer() +
                    " vs " + fullGame.getBlackPlayer());

            Scene scene = new Scene(root, 1600, 1000);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);

            // Make window resizable
            stage.setResizable(true);
            stage.setMinWidth(1200);
            stage.setMinHeight(800);

            stage.show();

        } catch (SQLException | IOException e) {
            logger.error("Failed to view game", e);
            showError("Failed to open game: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Game selectedGame = historyTable.getSelectionModel().getSelectedItem();

        if (selectedGame == null) {
            showWarning("No Selection", "Please select a game to delete.");
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Deletion");
        confirmAlert.setHeaderText("Delete Game");
        confirmAlert.setContentText("Are you sure you want to delete this game?\n" +
                selectedGame.getWhitePlayer() + " vs " +
                selectedGame.getBlackPlayer());

        if (confirmAlert.showAndWait().get() == ButtonType.OK) {
            try {
                gameDAO.deleteGame(selectedGame.getGameId());
                games.remove(selectedGame);
                logger.info("Deleted game {}", selectedGame.getGameId());
            } catch (SQLException e) {
                logger.error("Failed to delete game", e);
                showError("Failed to delete game: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadGames();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}