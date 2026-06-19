package com.chess.analyzer.model;

// Model class representing a single chess move with analysis
public class Move {
    // Unique database identifier
    private int moveId;
    
    // Reference to parent game ID
    private int gameId;
    
    // Move number (1, 2, 3...)
    private int moveNumber;
    
    // Which player made this move (WHITE or BLACK)
    private PlayerColor playerColor;
    
    // Move notation in standard algebraic notation (e.g., "Nf3", "e4")
    private String moveNotation;
    
    // FEN position before the move
    private String fenBefore;
    
    // FEN position after the move
    private String fenAfter;
    
    // Engine evaluation in pawns before the move (positive = White advantage)
    private Double evaluationBefore;
    
    // Engine evaluation in pawns after the move
    private Double evaluationAfter;
    
    // Best move suggested by engine (in UCI format)
    private String bestMove;
    
    // Move quality classification
    private MoveClassification classification;
    
    // Loss in centipawns compared to best move
    private Integer centipawnLoss;
    
    // Time spent on this move in milliseconds
    private Integer timeSpent;
    
    // Whether this move captured an opponent's piece
    private boolean isCapture;
    
    // Whether this move put opponent in check
    private boolean isCheck;
    
    // Whether this move was castling
    private boolean isCastle;

    // Getters and Setters
    public int getMoveId() { return moveId; }
    public void setMoveId(int moveId) { this.moveId = moveId; }

    public int getGameId() { return gameId; }
    public void setGameId(int gameId) { this.gameId = gameId; }

    public int getMoveNumber() { return moveNumber; }
    public void setMoveNumber(int moveNumber) { this.moveNumber = moveNumber; }

    public PlayerColor getPlayerColor() { return playerColor; }
    public void setPlayerColor(PlayerColor playerColor) { this.playerColor = playerColor; }

    public String getMoveNotation() { return moveNotation; }
    public void setMoveNotation(String moveNotation) { this.moveNotation = moveNotation; }

    public String getFenBefore() { return fenBefore; }
    public void setFenBefore(String fenBefore) { this.fenBefore = fenBefore; }

    public String getFenAfter() { return fenAfter; }
    public void setFenAfter(String fenAfter) { this.fenAfter = fenAfter; }

    public Double getEvaluationBefore() { return evaluationBefore; }
    public void setEvaluationBefore(Double evaluationBefore) {
        this.evaluationBefore = evaluationBefore;
    }

    public Double getEvaluationAfter() { return evaluationAfter; }
    public void setEvaluationAfter(Double evaluationAfter) {
        this.evaluationAfter = evaluationAfter;
    }

    public String getBestMove() { return bestMove; }
    public void setBestMove(String bestMove) { this.bestMove = bestMove; }

    public MoveClassification getClassification() { return classification; }
    public void setClassification(MoveClassification classification) {
        this.classification = classification;
    }

    public Integer getCentipawnLoss() { return centipawnLoss; }
    public void setCentipawnLoss(Integer centipawnLoss) { this.centipawnLoss = centipawnLoss; }

    public Integer getTimeSpent() { return timeSpent; }
    public void setTimeSpent(Integer timeSpent) { this.timeSpent = timeSpent; }

    public boolean isCapture() { return isCapture; }
    public void setCapture(boolean capture) { isCapture = capture; }

    public boolean isCheck() { return isCheck; }
    public void setCheck(boolean check) { isCheck = check; }

    public boolean isCastle() { return isCastle; }
    public void setCastle(boolean castle) { isCastle = castle; }
}
