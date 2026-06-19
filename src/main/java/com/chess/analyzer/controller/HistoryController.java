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
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

// Controller for the game history view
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

    @FXML
    private Label infoLabel;

    @FXML
    private Label statsLabel;

    private GameDAO gameDAO;
    private ObservableList<Game> games;

    @FXML
    public void initialize() {
        logger.info("=== Initializing HistoryController ===");

        try {
            gameDAO = new GameDAO();
            games = FXCollections.observableArrayList();

            setupTable();
            loadGames();

            logger.info("=== HistoryController initialized successfully ===");
        } catch (Exception e) {
            logger.error("FATAL: Failed to initialize HistoryController", e);
            showError("Failed to initialize history view: " + e.getMessage());
        }
    }

    private void setupTable() {
        logger.info("Setting up history table...");

        try {
            // Setup cell value factories
            gameIdColumn.setCellValueFactory(new PropertyValueFactory<>("gameId"));
            whitePlayerColumn.setCellValueFactory(new PropertyValueFactory<>("whitePlayer"));
            blackPlayerColumn.setCellValueFactory(new PropertyValueFactory<>("blackPlayer"));
            resultColumn.setCellValueFactory(new PropertyValueFactory<>("result"));
            dateColumn.setCellValueFactory(new PropertyValueFactory<>("gameDate"));
            whiteAccuracyColumn.setCellValueFactory(new PropertyValueFactory<>("whiteAccuracy"));
            blackAccuracyColumn.setCellValueFactory(new PropertyValueFactory<>("blackAccuracy"));
            whiteRatingColumn.setCellValueFactory(new PropertyValueFactory<>("estimatedWhiteRating"));
            blackRatingColumn.setCellValueFactory(new PropertyValueFactory<>("estimatedBlackRating"));

            // Format date column
            dateColumn.setCellFactory(column -> new TableCell<Game, LocalDate>() {
                @Override
                protected void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                    }
                }
            });

            // Format accuracy columns
            whiteAccuracyColumn.setCellFactory(column -> new TableCell<Game, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText("N/A");
                    } else {
                        setText(String.format("%.1f%%", item));

                        // Color code based on accuracy
                        if (item >= 90) {
                            setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                        } else if (item >= 80) {
                            setStyle("-fx-text-fill: #2980b9;");
                        } else if (item >= 70) {
                            setStyle("-fx-text-fill: #f39c12;");
                        } else {
                            setStyle("-fx-text-fill: #e74c3c;");
                        }
                    }
                }
            });

            blackAccuracyColumn.setCellFactory(column -> new TableCell<Game, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText("N/A");
                    } else {
                        setText(String.format("%.1f%%", item));

                        // Color code based on accuracy
                        if (item >= 90) {
                            setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                        } else if (item >= 80) {
                            setStyle("-fx-text-fill: #2980b9;");
                        } else if (item >= 70) {
                            setStyle("-fx-text-fill: #f39c12;");
                        } else {
                            setStyle("-fx-text-fill: #e74c3c;");
                        }
                    }
                }
            });

            // Format rating columns
            whiteRatingColumn.setCellFactory(column -> new TableCell<Game, Integer>() {
                @Override
                protected void updateItem(Integer item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText("N/A");
                    } else {
                        setText("~" + item);
                    }
                }
            });

            blackRatingColumn.setCellFactory(column -> new TableCell<Game, Integer>() {
                @Override
                protected void updateItem(Integer item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText("N/A");
                    } else {
                        setText("~" + item);
                    }
                }
            });

            // Set items
            historyTable.setItems(games);

            // Enable row selection
            historyTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

            // Double-click to view
            historyTable.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) {
                    handleView();
                }
            });

            // Make table resize nicely - use modern unconstrained policy
            historyTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);

            logger.info("✓ Table setup complete");

        } catch (Exception e) {
            logger.error("✗ Error setting up table", e);
            throw new RuntimeException("Failed to setup table", e);
        }
    }

    private void loadGames() {
        logger.info("Loading games from database...");

        try {
            games.clear();
            var loadedGames = gameDAO.getAllGames();

            logger.info("Database returned {} games", loadedGames.size());

            if (loadedGames.isEmpty()) {
                logger.warn("No games found in database");

                // Update info label
                if (infoLabel != null) {
                    infoLabel.setText("No games found. Analyze a PGN file to get started!");
                    infoLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #e67e22; -fx-font-style: italic; -fx-font-weight: bold;");
                }

                // Update stats label
                if (statsLabel != null) {
                    statsLabel.setText("Total Games: 0");
                }

                showInfo("No games found in history. Analyze a game to see it here!");
            } else {
                games.addAll(loadedGames);
                logger.info("✓ Loaded {} games successfully", games.size());

                // Update info label
                if (infoLabel != null) {
                    infoLabel.setText("Double-click a game to view analysis");
                    infoLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");
                }

                // Update stats label
                if (statsLabel != null) {
                    statsLabel.setText(String.format("Total Games: %d", games.size()));
                }

                // Debug: Print first game
                if (!games.isEmpty()) {
                    Game firstGame = games.get(0);
                    logger.debug("First game: {} vs {}, Date: {}, Accuracy: {}% / {}%",
                            firstGame.getWhitePlayer(),
                            firstGame.getBlackPlayer(),
                            firstGame.getGameDate(),
                            firstGame.getWhiteAccuracy(),
                            firstGame.getBlackAccuracy());
                }
            }

        } catch (SQLException e) {
            logger.error("✗ Failed to load games from database", e);
            showError("Failed to load game history: " + e.getMessage());
        } catch (Exception e) {
            logger.error("✗ Unexpected error loading games", e);
            showError("Unexpected error: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();
        logger.info("Searching for: '{}'", searchText);

        if (searchText.isEmpty()) {
            logger.info("Empty search, loading all games");
            loadGames();
            return;
        }

        try {
            games.clear();
            var searchResults = gameDAO.searchGames(searchText);
            games.addAll(searchResults);

            logger.info("✓ Search found {} games", games.size());

            // Update stats label
            if (statsLabel != null) {
                statsLabel.setText(String.format("Found: %d games", games.size()));
            }

            if (games.isEmpty()) {
                showInfo("No games found matching '" + searchText + "'");
            }

        } catch (SQLException e) {
            logger.error("✗ Search failed", e);
            showError("Search failed: " + e.getMessage());
        }
    }

    @FXML
    private void handleView() {
        Game selectedGame = historyTable.getSelectionModel().getSelectedItem();

        if (selectedGame == null) {
            logger.warn("View attempted with no game selected");
            showWarning("No Selection", "Please select a game to view.");
            return;
        }

        logger.info("Opening game {} for viewing", selectedGame.getGameId());

        try {
            // Load full game with moves
            Game fullGame = gameDAO.getGameById(selectedGame.getGameId());

            if (fullGame == null) {
                throw new SQLException("Game not found: " + selectedGame.getGameId());
            }

            var moves = gameDAO.getMovesForGame(selectedGame.getGameId());
            fullGame.setMoves(moves);

            logger.info("Loaded game with {} moves", moves.size());

            if (moves.isEmpty()) {
                logger.warn("Game {} has no moves!", selectedGame.getGameId());
                showWarning("No Moves", "This game has no moves recorded.");
                return;
            }

            // Open analysis view
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/analysis.fxml"));
            Parent root = loader.load();

            AnalysisController controller = loader.getController();
            controller.setGame(fullGame);

            Stage stage = new Stage();
            stage.setTitle("Chess Analysis - " + fullGame.getWhitePlayer() +
                    " vs " + fullGame.getBlackPlayer());

            // Set icon
            try {
                InputStream iconStream = getClass().getResourceAsStream("/images/icon.png");
                if (iconStream != null) {
                    stage.getIcons().add(new Image(iconStream));
                }
            } catch (Exception e) {
                logger.warn("Could not load icon for analysis window");
            }

            Scene scene = new Scene(root, 1600, 1000);

            // Load CSS
            var cssUrl = getClass().getResource("/css/styles.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }

            stage.setScene(scene);
            stage.setResizable(true);
            stage.setMinWidth(1200);
            stage.setMinHeight(800);
            stage.setMaximized(true);

            stage.show();

            logger.info("✓ Analysis window opened successfully");

        } catch (SQLException e) {
            logger.error("✗ Database error loading game", e);
            showError("Failed to load game from database: " + e.getMessage());
        } catch (IOException e) {
            logger.error("✗ Failed to load analysis view", e);
            showError("Failed to open analysis window: " + e.getMessage());
        } catch (Exception e) {
            logger.error("✗ Unexpected error opening game", e);
            showError("Unexpected error: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Game selectedGame = historyTable.getSelectionModel().getSelectedItem();

        if (selectedGame == null) {
            logger.warn("Delete attempted with no game selected");
            showWarning("No Selection", "Please select a game to delete.");
            return;
        }

        logger.info("Delete requested for game {}", selectedGame.getGameId());

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Deletion");
        confirmAlert.setHeaderText("Delete Game");
        confirmAlert.setContentText("Are you sure you want to delete this game?\n\n" +
                selectedGame.getWhitePlayer() + " vs " +
                selectedGame.getBlackPlayer() + "\n" +
                "Date: " + selectedGame.getGameDate());

        if (confirmAlert.showAndWait().get() == ButtonType.OK) {
            try {
                gameDAO.deleteGame(selectedGame.getGameId());
                games.remove(selectedGame);

                // Update stats label after deletion
                if (statsLabel != null) {
                    statsLabel.setText(String.format("Total Games: %d", games.size()));
                }

                logger.info("✓ Deleted game {}", selectedGame.getGameId());
                showInfo("Game deleted successfully");
            } catch (SQLException e) {
                logger.error("✗ Failed to delete game {}", selectedGame.getGameId(), e);
                showError("Failed to delete game: " + e.getMessage());
            }
        } else {
            logger.info("Delete cancelled by user");
        }
    }

    @FXML
    private void handleRefresh() {
        logger.info("Refresh requested");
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

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
