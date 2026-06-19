package com.chess.analyzer.controller;

import com.chess.analyzer.model.Game;
import com.chess.analyzer.model.Move;
import com.chess.analyzer.model.PlayerColor;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Controller for the detailed game analysis view
public class AnalysisController {
    private static final Logger logger = LoggerFactory.getLogger(AnalysisController.class);
    @FXML
    private Label gameInfoLabel;
    @FXML
    private Label whiteAccuracyLabel;
    @FXML
    private Label blackAccuracyLabel;
    @FXML
    private Label whiteRatingLabel;
    @FXML
    private Label blackRatingLabel;
    @FXML
    private TableView<Move> movesTable;
    @FXML
    private TableColumn<Move, Integer> moveNumberColumn;
    @FXML
    private TableColumn<Move, String> whiteMoveColumn;
    @FXML
    private TableColumn<Move, String> whiteMoveClassColumn;
    @FXML
    private TableColumn<Move, String> blackMoveColumn;
    @FXML
    private TableColumn<Move, String> blackMoveClassColumn;
    @FXML
    private TableColumn<Move, String> evaluationColumn;
    @FXML
    private LineChart<Number, Number> evaluationChart;
    @FXML
    private GridPane chessBoard;
    @FXML
    private TextArea moveDetailsArea;
    @FXML
    private Button firstMoveButton;
    @FXML
    private Button previousMoveButton;
    @FXML
    private Button nextMoveButton;
    @FXML
    private Button lastMoveButton;
    @FXML
    private Label currentMoveLabel;
    @FXML
    private Label totalMovesLabel;
    @FXML
    private Label avgLossWhiteLabel;
    @FXML
    private Label avgLossBlackLabel;

    private Game game;
    private int currentMoveIndex = -1;
    @FXML
    public void initialize() {
        setupMovesTable();
        setupEvaluationChart();
        setupTooltips();
        movesTable.getSelectionModel().selectedItemProperty().addListener((
                obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                int index = game.getMoves().indexOf(newSelection);
                if (index >= 0) {
                    currentMoveIndex = index;
                    updateMoveDisplay();
                }
            }
        });
    }

    private void setupTooltips() {
        if (firstMoveButton != null) {
            firstMoveButton.setTooltip(new Tooltip("Go to first move"));
        }
        if (previousMoveButton != null) {
            previousMoveButton.setTooltip(new Tooltip("Previous move"));
        }
        if (nextMoveButton != null) {
            nextMoveButton.setTooltip(new Tooltip("Next move"));
        }
        if (lastMoveButton != null) {
            lastMoveButton.setTooltip(new Tooltip("Go to last move"));
        }
    }

    public void setGame(Game game) {
        this.game = game;

        if (game.getMoves() == null || game.getMoves().isEmpty()) {
            logger.error("Game has no moves!");
            showError("No moves found in game analysis");
            return;
        }

        logger.info("Setting game with {} moves", game.getMoves().size());

        displayGameInfo();
        populateMovesTable();
        populateEvaluationChart();
        updateStatistics();

        // Show starting position
        displayStartingPosition();

        // Show first move details
        if (!game.getMoves().isEmpty()) {
            currentMoveIndex = 0;
            updateMoveDisplay();
        }
    }

    private void updateStatistics() {
        if (game == null || game.getMoves() == null) return;
        if (totalMovesLabel != null) {
            totalMovesLabel.setText(String.valueOf(game.getMoves().size()));
        }
        int whiteLoss = 0, blackLoss = 0;
        int whiteCount = 0, blackCount = 0;
        for (Move move : game.getMoves()) {
            if (move.getCentipawnLoss() != null) {
                if (move.getPlayerColor() == PlayerColor.WHITE) {
                    whiteLoss += move.getCentipawnLoss();
                    whiteCount++;
                } else {blackLoss += move.getCentipawnLoss();blackCount++;}
            }
        }
        if (avgLossWhiteLabel != null) {
            avgLossWhiteLabel.setText(whiteCount > 0
                    ? String.format("%d cp", whiteLoss / whiteCount)
                    : "0 cp");
        }
        if (avgLossBlackLabel != null) {
            avgLossBlackLabel.setText(blackCount > 0
                    ? String.format("%d cp", blackLoss / blackCount)
                    : "0 cp");
        }
    }

    private void setupMovesTable() {
        moveNumberColumn.setCellValueFactory(new PropertyValueFactory<>("moveNumber"));
        whiteMoveColumn.setCellValueFactory(cellData -> {
            Move move = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                    move.getPlayerColor() == PlayerColor.WHITE ? move.getMoveNotation() : ""
            );
        });
        whiteMoveClassColumn.setCellValueFactory(cellData -> {
            Move move = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                    move.getPlayerColor() == PlayerColor.WHITE && move.getClassification() != null
                            ? move.getClassification().getDisplayName() : ""
            );
        });
        blackMoveColumn.setCellValueFactory(cellData -> {
            Move move = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                    move.getPlayerColor() == PlayerColor.BLACK ? move.getMoveNotation() : ""
            );
        });
        blackMoveClassColumn.setCellValueFactory(cellData -> {
            Move move = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                    move.getPlayerColor() == PlayerColor.BLACK && move.getClassification() != null
                            ? move.getClassification().getDisplayName() : ""
            );
        });
        evaluationColumn.setCellValueFactory(cellData -> {
            Move move = cellData.getValue();
            Double eval = move.getEvaluationAfter();
            if (eval == null) return new javafx.beans.property.SimpleStringProperty("0.00");
            return new javafx.beans.property.SimpleStringProperty(String.format("%.2f", eval));
        });
        whiteMoveClassColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: " + getColorForClassification(item) +
                            "; -fx-background-radius: 3px; -fx-padding: 4 8;");
                }
            }
        });
        blackMoveClassColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: " + getColorForClassification(item) +
                            "; -fx-background-radius: 3px; -fx-padding: 4 8;");
                }
            }
        });
    }

    private void setupEvaluationChart() {
        evaluationChart.setTitle("Position Evaluation");
        NumberAxis xAxis = (NumberAxis) evaluationChart.getXAxis();
        xAxis.setLabel("Move Number");
        NumberAxis yAxis = (NumberAxis) evaluationChart.getYAxis();
        yAxis.setLabel("Evaluation (Pawns)");
    }

    private void displayGameInfo() {
        gameInfoLabel.setText(String.format("%s vs %s - %s",
                game.getWhitePlayer(), game.getBlackPlayer(),
                game.getGameDate() != null ? game.getGameDate().toString() : "Unknown Date"));

        // Fix null pointer for accuracies
        Double whiteAcc = game.getWhiteAccuracy();
        Double blackAcc = game.getBlackAccuracy();

        whiteAccuracyLabel.setText(whiteAcc != null ? String.format("%.1f%%", whiteAcc) : "N/A");
        blackAccuracyLabel.setText(blackAcc != null ? String.format("%.1f%%", blackAcc) : "N/A");

        Integer whiteRating = game.getEstimatedWhiteRating();
        Integer blackRating = game.getEstimatedBlackRating();

        whiteRatingLabel.setText(whiteRating != null ? String.format("~%d", whiteRating) : "N/A");
        blackRatingLabel.setText(blackRating != null ? String.format("~%d", blackRating) : "N/A");

        logger.info("Displayed game info - White: {}%, Black: {}%", whiteAcc, blackAcc);
    }

    private void populateMovesTable() {
        movesTable.getItems().clear();
        movesTable.getItems().addAll(game.getMoves());
        logger.info("Populated moves table with {} moves", game.getMoves().size());
    }

    private void populateEvaluationChart() {
        evaluationChart.getData().clear();
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName("Evaluation");
        for (int i = 0; i < game.getMoves().size(); i++) {
            Move move = game.getMoves().get(i);
            Double eval = move.getEvaluationAfter();

            if (eval != null) {
                // Clamp evaluation for display
                double clampedEval = eval;
                if (clampedEval > 10) clampedEval = 10;
                if (clampedEval < -10) clampedEval = -10;

                series.getData().add(new XYChart.Data<>(i + 1, clampedEval));
            }
        }
        evaluationChart.getData().add(series);
        logger.info("Populated evaluation chart with {} points", series.getData().size());
    }

    private void displayStartingPosition() {
        String startingFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
        displayBoardFromFen(startingFen);
    }

    private void displayBoardFromFen(String fen) {
        if (fen == null || fen.isEmpty()) {
            logger.warn("Empty FEN, showing starting position");
            displayStartingPosition();
            return;
        }

        chessBoard.getChildren().clear();

        try {
            // Parse FEN - first part is piece placement
            String[] fenParts = fen.split(" ");
            String piecePlacement = fenParts[0];
            String[] ranks = piecePlacement.split("/");

            for (int row = 0; row < 8; row++) {
                int col = 0;
                String rank = ranks[row];

                for (char c : rank.toCharArray()) {
                    if (Character.isDigit(c)) {
                        // Empty squares
                        int emptySquares = Character.getNumericValue(c);
                        for (int i = 0; i < emptySquares; i++) {
                            if (col < 8) {
                                StackPane square = createSquare(row, col);
                                chessBoard.add(square, col, row);
                                col++;
                            }
                        }
                    } else {
                        // Piece
                        if (col < 8) {
                            StackPane square = createSquare(row, col);
                            Label pieceLabel = createPieceLabel(c);
                            square.getChildren().add(pieceLabel);
                            chessBoard.add(square, col, row);
                            col++;
                        }
                    }
                }
            }

            logger.debug("Displayed board from FEN: {}", fen.substring(0, Math.min(20, fen.length())));

        } catch (Exception e) {
            logger.error("Error displaying board from FEN: {}", e.getMessage());
            displayEmptyBoard();
        }
    }

    private void displayEmptyBoard() {
        chessBoard.getChildren().clear();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                StackPane square = createSquare(row, col);
                chessBoard.add(square, col, row);
            }
        }
    }

    private StackPane createSquare(int row, int col) {
        StackPane square = new StackPane();
        Rectangle rect = new Rectangle(60, 60);

        // Professional chess.com style colors
        if ((row + col) % 2 == 0) {
            rect.setFill(Color.web("#EEEED2")); // Light squares
        } else {
            rect.setFill(Color.web("#769656")); // Dark green squares
        }

        square.getChildren().add(rect);
        return square;
    }

    private Label createPieceLabel(char piece) {
        Label label = new Label(getPieceUnicode(piece));
        label.setFont(Font.font("Arial Unicode MS", 42)); // Slightly larger

        if (Character.isUpperCase(piece)) {
            // White pieces with strong black outline for maximum visibility
            label.setStyle(
                    "-fx-text-fill: #FFFFFF; " +
                            "-fx-effect: " +
                            "dropshadow(gaussian, #000000, 2, 1.0, 0, 0), " +
                            "dropshadow(gaussian, #000000, 1, 1.0, 1, 1), " +
                            "dropshadow(gaussian, #000000, 1, 1.0, -1, -1);"
            );
        } else {
            // Black pieces with subtle outline
            label.setStyle(
                    "-fx-text-fill: #000000; " +
                            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.4), 1, 0.7, 0, 0);"
            );
        }

        return label;
    }

    private String getPieceUnicode(char piece) {
        switch (piece) {
            // White pieces
            case 'K': return "♔";
            case 'Q': return "♕";
            case 'R': return "♖";
            case 'B': return "♗";
            case 'N': return "♘";
            case 'P': return "♙";
            // Black pieces
            case 'k': return "♚";
            case 'q': return "♛";
            case 'r': return "♜";
            case 'b': return "♝";
            case 'n': return "♞";
            case 'p': return "♟";
            default: return "";
        }
    }

    @FXML
    private void handleFirstMove() {
        if (game.getMoves().isEmpty()) return;
        currentMoveIndex = 0;
        updateMoveDisplay();
    }

    @FXML
    private void handlePreviousMove() {
        if (currentMoveIndex > 0) {
            currentMoveIndex--;
            updateMoveDisplay();
        } else {
            // Show starting position
            displayStartingPosition();
            moveDetailsArea.clear();
            updateCurrentMoveLabel();
        }
    }

    @FXML
    private void handleNextMove() {
        if (currentMoveIndex < game.getMoves().size() - 1) {
            currentMoveIndex++;
            updateMoveDisplay();
        }
    }

    @FXML
    private void handleLastMove() {
        if (game.getMoves().isEmpty()) return;
        currentMoveIndex = game.getMoves().size() - 1;
        updateMoveDisplay();
    }

    private void updateCurrentMoveLabel() {
        if (currentMoveLabel != null && game != null) {
            currentMoveLabel.setText(String.format("Move: %d/%d",
                    currentMoveIndex + 1, game.getMoves().size()));
        }
    }

    private void updateMoveDisplay() {
        if (currentMoveIndex < 0 || currentMoveIndex >= game.getMoves().size()) {
            logger.warn("Invalid move index: {}", currentMoveIndex);
            return;
        }

        Move move = game.getMoves().get(currentMoveIndex);

        // Select in table
        movesTable.getSelectionModel().select(move);
        movesTable.scrollTo(move);

        // Update move label
        updateCurrentMoveLabel();

        // Update board
        String fen = move.getFenAfter();
        if (fen != null && !fen.isEmpty()) {
            displayBoardFromFen(fen);
        } else {
            logger.warn("Move has no FEN: {}", move.getMoveNotation());
        }

        // Update move details with better formatting
        StringBuilder details = new StringBuilder();

        // Header
        details.append("═══════════════════════════════════════════════\n");
        details.append(String.format("  MOVE %d: %s\n", move.getMoveNumber(), move.getMoveNotation()));
        details.append("═══════════════════════════════════════════════\n\n");

        // Player info
        details.append(String.format("Player:           %s\n", move.getPlayerColor()));

        // Classification with emoji
        String classification = move.getClassification() != null
                ? move.getClassification().getDisplayName()
                : "N/A";
        String emoji = getClassificationEmoji(classification);
        details.append(String.format("Classification:   %s %s\n", emoji, classification));

        // Centipawn loss
        int cpLoss = move.getCentipawnLoss() != null ? move.getCentipawnLoss() : 0;
        details.append(String.format("Centipawn Loss:   %d cp\n", cpLoss));

        details.append("\n───────────────────────────────────────────────\n\n");

        // Evaluations
        if (move.getEvaluationBefore() != null) {
            details.append(String.format("Eval Before:      %+.2f\n", move.getEvaluationBefore()));
        }
        if (move.getEvaluationAfter() != null) {
            details.append(String.format("Eval After:       %+.2f\n", move.getEvaluationAfter()));
        }

        // Best move
        details.append(String.format("\nBest Move:        %s\n",
                move.getBestMove() != null ? move.getBestMove() : "N/A"));

        // FEN
        if (move.getFenAfter() != null) {
            details.append("\n───────────────────────────────────────────────\n");
            details.append("FEN:\n");
            details.append(move.getFenAfter());
        }

        moveDetailsArea.setText(details.toString());

        logger.debug("Updated display for move {}: {}", currentMoveIndex, move.getMoveNotation());
    }

    private String getClassificationEmoji(String classification) {
        if (classification == null) return "●";

        switch (classification.toLowerCase()) {
            case "brilliant": return "💎";
            case "great": return "⭐";
            case "best": return "✓";
            case "excellent": return "👍";
            case "good": return "○";
            case "book": return "📖";
            case "inaccuracy": return "?!";
            case "mistake": return "?";
            case "blunder": return "??";
            default: return "●";
        }
    }

    private String getColorForClassification(String classification) {
        if (classification == null) return "#FFFFFF";

        switch (classification.toLowerCase()) {
            case "brilliant": return "#1BACA6";
            case "great": return "#5C9FA8";
            case "best": return "#96BC4B";
            case "excellent": return "#96AF8B";
            case "good": return "#A0A0A0";
            case "inaccuracy": return "#F0C15C";
            case "mistake": return "#E8A641";
            case "blunder": return "#CA3431";
            case "book": return "#A88865";
            default: return "#FFFFFF";
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

}
