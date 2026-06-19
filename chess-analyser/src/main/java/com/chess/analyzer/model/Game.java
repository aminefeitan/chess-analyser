package com.chess.analyzer.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Game.java
public class Game {
    private int gameId;
    private String whitePlayer;
    private String blackPlayer;
    private Integer whiteRating;
    private Integer blackRating;
    private String result;
    private String event;
    private String site;
    private LocalDate gameDate;
    private String pgnText;
    private Double whiteAccuracy;
    private Double blackAccuracy;
    private Integer estimatedWhiteRating;
    private Integer estimatedBlackRating;
    private Integer totalMoves;
    private String openingName;
    private String ecoCode;
    private String timeControl;
    private LocalDateTime analysisDate;
    private List<Move> moves;

    public Game() {
        this.moves = new ArrayList<>();
    }

    // Getters and Setters
    public int getGameId() { return gameId; }
    public void setGameId(int gameId) { this.gameId = gameId; }

    public String getWhitePlayer() { return whitePlayer; }
    public void setWhitePlayer(String whitePlayer) { this.whitePlayer = whitePlayer; }

    public String getBlackPlayer() { return blackPlayer; }
    public void setBlackPlayer(String blackPlayer) { this.blackPlayer = blackPlayer; }

    public Integer getWhiteRating() { return whiteRating; }
    public void setWhiteRating(Integer whiteRating) { this.whiteRating = whiteRating; }

    public Integer getBlackRating() { return blackRating; }
    public void setBlackRating(Integer blackRating) { this.blackRating = blackRating; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }

    public String getSite() { return site; }
    public void setSite(String site) { this.site = site; }

    public LocalDate getGameDate() { return gameDate; }
    public void setGameDate(LocalDate gameDate) { this.gameDate = gameDate; }

    public String getPgnText() { return pgnText; }
    public void setPgnText(String pgnText) { this.pgnText = pgnText; }

    public Double getWhiteAccuracy() { return whiteAccuracy; }
    public void setWhiteAccuracy(Double whiteAccuracy) { this.whiteAccuracy = whiteAccuracy; }

    public Double getBlackAccuracy() { return blackAccuracy; }
    public void setBlackAccuracy(Double blackAccuracy) { this.blackAccuracy = blackAccuracy; }

    public Integer getEstimatedWhiteRating() { return estimatedWhiteRating; }
    public void setEstimatedWhiteRating(Integer estimatedWhiteRating) {
        this.estimatedWhiteRating = estimatedWhiteRating;
    }

    public Integer getEstimatedBlackRating() { return estimatedBlackRating; }
    public void setEstimatedBlackRating(Integer estimatedBlackRating) {
        this.estimatedBlackRating = estimatedBlackRating;
    }

    public Integer getTotalMoves() { return totalMoves; }
    public void setTotalMoves(Integer totalMoves) { this.totalMoves = totalMoves; }

    public String getOpeningName() { return openingName; }
    public void setOpeningName(String openingName) { this.openingName = openingName; }

    public String getEcoCode() { return ecoCode; }
    public void setEcoCode(String ecoCode) { this.ecoCode = ecoCode; }

    public String getTimeControl() { return timeControl; }
    public void setTimeControl(String timeControl) { this.timeControl = timeControl; }

    public LocalDateTime getAnalysisDate() { return analysisDate; }
    public void setAnalysisDate(LocalDateTime analysisDate) { this.analysisDate = analysisDate; }

    public List<Move> getMoves() { return moves; }
    public void setMoves(List<Move> moves) { this.moves = moves; }

    public void addMove(Move move) { this.moves.add(move); }
}