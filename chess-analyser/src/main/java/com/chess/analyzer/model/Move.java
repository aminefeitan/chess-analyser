package com.chess.analyzer.model;

public class Move {
    private int moveId;
    private int gameId;
    private int moveNumber;
    private PlayerColor playerColor;
    private String moveNotation;
    private String fenBefore;
    private String fenAfter;
    private Double evaluationBefore;
    private Double evaluationAfter;
    private String bestMove;
    private MoveClassification classification;
    private Integer centipawnLoss;
    private Integer timeSpent;
    private boolean isCapture;
    private boolean isCheck;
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
