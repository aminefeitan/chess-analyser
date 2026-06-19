package com.chess.analyzer.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Model class representing a chess game
public class Game {
    // Unique database identifier
    private int gameId;
    
    // White player's name
    private String whitePlayer;
    
    // Black player's name
    private String blackPlayer;
    
    // White player's rating (if available)
    private Integer whiteRating;
    
    // Black player's rating (if available)
    private Integer blackRating;
    
    // Game result: "1-0" (White wins), "0-1" (Black wins), "1/2-1/2" (Draw)
    private String result;
    
    // Event/tournament name
    private String event;
    
    // Location where game was played
    private String site;
    
    // Date the game was played
    private LocalDate gameDate;
    
    // Original PGN text of the game
    private String pgnText;
    
    // White player's accuracy percentage (0-100)
    private Double whiteAccuracy;
    
    // Black player's accuracy percentage (0-100)
    private Double blackAccuracy;
    
    // Estimated rating for White based on move quality
    private Integer estimatedWhiteRating;
    
    // Estimated rating for Black based on move quality
    private Integer estimatedBlackRating;
    
    // Total number of moves in the game
    private Integer totalMoves;
    
    // Opening name (e.g., "Sicilian Defense")
    private String openingName;
    
    // ECO (Encyclopedia of Chess Openings) code
    private String ecoCode;
    
    // Time control format (e.g., "180+2")
    private String timeControl;
    
    // Date and time when analysis was performed
    private LocalDateTime analysisDate;
    
    // List of all moves in the game with analysis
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