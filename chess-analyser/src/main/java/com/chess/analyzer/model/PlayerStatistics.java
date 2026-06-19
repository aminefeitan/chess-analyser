package com.chess.analyzer.model;

import java.time.LocalDateTime;

class PlayerStatistics {
    private int statId;
    private String playerName;
    private int totalGames;
    private int wins;
    private int losses;
    private int draws;
    private Double avgAccuracy;
    private Double avgCentipawnLoss;
    private int brilliantMoves;
    private int greatMoves;
    private int bestMoves;
    private int excellentMoves;
    private int goodMoves;
    private int inaccuracies;
    private int mistakes;
    private int blunders;
    private Integer avgEstimatedRating;
    private Double highestAccuracy;
    private Double lowestAccuracy;
    private LocalDateTime lastUpdated;

    // Getters and Setters
    public int getStatId() { return statId; }
    public void setStatId(int statId) { this.statId = statId; }

    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }

    public int getTotalGames() { return totalGames; }
    public void setTotalGames(int totalGames) { this.totalGames = totalGames; }

    public int getWins() { return wins; }
    public void setWins(int wins) { this.wins = wins; }

    public int getLosses() { return losses; }
    public void setLosses(int losses) { this.losses = losses; }

    public int getDraws() { return draws; }
    public void setDraws(int draws) { this.draws = draws; }

    public Double getAvgAccuracy() { return avgAccuracy; }
    public void setAvgAccuracy(Double avgAccuracy) { this.avgAccuracy = avgAccuracy; }

    public Double getAvgCentipawnLoss() { return avgCentipawnLoss; }
    public void setAvgCentipawnLoss(Double avgCentipawnLoss) {
        this.avgCentipawnLoss = avgCentipawnLoss;
    }

    public int getBrilliantMoves() { return brilliantMoves; }
    public void setBrilliantMoves(int brilliantMoves) { this.brilliantMoves = brilliantMoves; }

    public int getGreatMoves() { return greatMoves; }
    public void setGreatMoves(int greatMoves) { this.greatMoves = greatMoves; }

    public int getBestMoves() { return bestMoves; }
    public void setBestMoves(int bestMoves) { this.bestMoves = bestMoves; }

    public int getExcellentMoves() { return excellentMoves; }
    public void setExcellentMoves(int excellentMoves) { this.excellentMoves = excellentMoves; }

    public int getGoodMoves() { return goodMoves; }
    public void setGoodMoves(int goodMoves) { this.goodMoves = goodMoves; }

    public int getInaccuracies() { return inaccuracies; }
    public void setInaccuracies(int inaccuracies) { this.inaccuracies = inaccuracies; }

    public int getMistakes() { return mistakes; }
    public void setMistakes(int mistakes) { this.mistakes = mistakes; }

    public int getBlunders() { return blunders; }
    public void setBlunders(int blunders) { this.blunders = blunders; }

    public Integer getAvgEstimatedRating() { return avgEstimatedRating; }
    public void setAvgEstimatedRating(Integer avgEstimatedRating) {
        this.avgEstimatedRating = avgEstimatedRating;
    }

    public Double getHighestAccuracy() { return highestAccuracy; }
    public void setHighestAccuracy(Double highestAccuracy) {
        this.highestAccuracy = highestAccuracy;
    }

    public Double getLowestAccuracy() { return lowestAccuracy; }
    public void setLowestAccuracy(Double lowestAccuracy) {
        this.lowestAccuracy = lowestAccuracy;
    }

    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }

    public double getWinPercentage() {
        return totalGames > 0 ? (wins * 100.0 / totalGames) : 0.0;
    }
}
