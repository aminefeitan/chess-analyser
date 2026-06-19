package com.chess.analyzer.controller;

import com.chess.analyzer.model.Game;
import com.chess.analyzer.model.Move;
import com.chess.analyzer.model.MoveClassification;
import com.chess.analyzer.model.PlayerColor;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private Game game;
    private int currentMoveIndex = -1;

    @FXML
    public void initialize() {
        setupMovesTable();
        setupEvaluationChart();

        // Add row click listener
        movesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                int index = game.getMoves().indexOf(newSelection);
                if (index >= 0) {
                    currentMoveIndex = index;
                    updateMoveDisplay();
                }
            }
        });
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

        // Show starting position
        displayStartingPosition();

        // Show first move details
        if (!game.getMoves().isEmpty()) {
            currentMoveIndex = 0;
            updateMoveDisplay();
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

        // Color-code classifications
        whiteMoveClassColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: " + getColorForClassification(item) + ";");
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
                    setStyle("-fx-background-color: " + getColorForClassification(item) + ";");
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

        // Checkerboard pattern
        if ((row + col) % 2 == 0) {
            rect.setFill(Color.web("#F0D9B5"));
        } else {
            rect.setFill(Color.web("#B58863"));
        }

        square.getChildren().add(rect);
        return square;
    }

    private Label createPieceLabel(char piece) {
        Label label = new Label(getPieceUnicode(piece));
        label.setFont(Font.font("Arial Unicode MS", 40));
        label.setStyle("-fx-text-fill: " + (Character.isUpperCase(piece) ? "white" : "black") + ";");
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

    private void updateMoveDisplay() {
        if (currentMoveIndex < 0 || currentMoveIndex >= game.getMoves().size()) {
            logger.warn("Invalid move index: {}", currentMoveIndex);
            return;
        }

        Move move = game.getMoves().get(currentMoveIndex);

        // Select in table
        movesTable.getSelectionModel().select(move);
        movesTable.scrollTo(move);

        // Update board
        String fen = move.getFenAfter();
        if (fen != null && !fen.isEmpty()) {
            displayBoardFromFen(fen);
        } else {
            logger.warn("Move has no FEN: {}", move.getMoveNotation());
        }

        // Update move details
        StringBuilder details = new StringBuilder();
        details.append(String.format("Move %d: %s\n", move.getMoveNumber(), move.getMoveNotation()));
        details.append(String.format("Player: %s\n", move.getPlayerColor()));
        details.append(String.format("Classification: %s\n",
                move.getClassification() != null ? move.getClassification().getDisplayName() : "N/A"));
        details.append(String.format("Centipawn Loss: %d\n",
                move.getCentipawnLoss() != null ? move.getCentipawnLoss() : 0));

        if (move.getEvaluationBefore() != null) {
            details.append(String.format("Eval Before: %.2f\n", move.getEvaluationBefore()));
        }
        if (move.getEvaluationAfter() != null) {
            details.append(String.format("Eval After: %.2f\n", move.getEvaluationAfter()));
        }

        details.append(String.format("Best Move: %s\n",
                move.getBestMove() != null ? move.getBestMove() : "N/A"));

        if (move.getFenAfter() != null) {
            details.append(String.format("\nFEN: %s", move.getFenAfter()));
        }

        moveDetailsArea.setText(details.toString());

        logger.debug("Updated display for move {}: {}", currentMoveIndex, move.getMoveNotation());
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