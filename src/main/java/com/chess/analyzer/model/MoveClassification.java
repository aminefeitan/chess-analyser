package com.chess.analyzer.model;

public enum MoveClassification {
    BRILLIANT("Brilliant", "#1BACA6"),
    GREAT("Great", "#5C9FA8"),
    BEST("Best", "#96BC4B"),
    EXCELLENT("Excellent", "#96AF8B"),
    GOOD("Good", "#A0A0A0"),
    INACCURACY("Inaccuracy", "#F0C15C"),
    MISTAKE("Mistake", "#E8A641"),
    BLUNDER("Blunder", "#CA3431"),
    BOOK("Book", "#A88865"),
    FORCED("Forced", "#7FA2C8");

    private final String displayName;
    private final String color;

    MoveClassification(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() { return displayName; }
    public String getColor() { return color; }

    @Override
    public String toString() { return displayName; }
}