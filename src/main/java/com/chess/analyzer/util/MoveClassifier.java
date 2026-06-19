package com.chess.analyzer.util;

import com.chess.analyzer.model.MoveClassification;

public class MoveClassifier {

    // Thresholds in centipawns (adjusted for better accuracy)
    private static final int BLUNDER_THRESHOLD = 200;
    private static final int MISTAKE_THRESHOLD = 100;
    private static final int INACCURACY_THRESHOLD = 50;
    private static final int GOOD_THRESHOLD = 20;
    private static final int EXCELLENT_THRESHOLD = 10;

    public MoveClassification classifyMove(int centipawnLoss, String bestMove,
                                           String playedMove, double positionEval) {
        // Book move (opening phase, likely theoretically sound)
        if (isBookMove(playedMove, positionEval)) {
            return MoveClassification.BOOK;
        }

        // Best move (or very close to it)
        if (centipawnLoss == 0 || isSameMove(bestMove, playedMove)) {
            return MoveClassification.BEST;
        }

        // Excellent move (very small loss)
        if (centipawnLoss <= EXCELLENT_THRESHOLD) {
            return MoveClassification.EXCELLENT;
        }

        // Good move (small loss)
        if (centipawnLoss <= GOOD_THRESHOLD) {
            return MoveClassification.GOOD;
        }

        // Check for brilliant move (sacrifice leading to advantage)
        if (isBrilliantMove(centipawnLoss, playedMove, positionEval)) {
            return MoveClassification.BRILLIANT;
        }

        // Great move (unexpected good move in complex position)
        if (isGreatMove(centipawnLoss, positionEval)) {
            return MoveClassification.GREAT;
        }

        // Inaccuracy (moderate loss)
        if (centipawnLoss <= INACCURACY_THRESHOLD) {
            return MoveClassification.INACCURACY;
        }

        // Mistake (significant loss)
        if (centipawnLoss <= MISTAKE_THRESHOLD) {
            return MoveClassification.MISTAKE;
        }

        // Blunder (major loss)
        if (centipawnLoss > BLUNDER_THRESHOLD) {
            return MoveClassification.BLUNDER;
        }

        // Default to mistake for moderate losses
        return MoveClassification.MISTAKE;
    }

    private boolean isSameMove(String move1, String move2) {
        if (move1 == null || move2 == null) {
            return false;
        }

        // Normalize moves (remove check/checkmate symbols, convert to lowercase)
        String normalized1 = move1.replaceAll("[+#]", "").toLowerCase().trim();
        String normalized2 = move2.replaceAll("[+#]", "").toLowerCase().trim();

        return normalized1.equals(normalized2);
    }

    private boolean isBookMove(String move, double positionEval) {
        // Simple heuristic: moves in the opening phase with balanced position
        // In a real implementation, you'd check against an opening book database
        return Math.abs(positionEval) < 0.5; // Roughly equal position
    }

    private boolean isBrilliantMove(int centipawnLoss, String move, double positionEval) {
        // Brilliant moves are typically:
        // 1. Sacrifices (indicated by capture notation with piece loss)
        // 2. That lead to a winning advantage
        // 3. Not obvious (some temporary loss acceptable)

        if (move == null) return false;

        // Check for sacrifice indicators
        boolean isSacrifice = move.contains("x") ||
                (move.length() > 1 && Character.isUpperCase(move.charAt(0)));

        // Allow some loss (20-40 cp) if it leads to winning advantage
        boolean leadsToAdvantage = positionEval > 2.0;
        boolean acceptableLoss = centipawnLoss >= 20 && centipawnLoss <= 40;

        return isSacrifice && leadsToAdvantage && acceptableLoss;
    }

    private boolean isGreatMove(int centipawnLoss, double positionEval) {
        // Great moves are found in complex positions (high material tension)
        // with very small loss

        // Heuristic: complex position has evaluation between -2 and +2
        boolean isComplexPosition = Math.abs(positionEval) < 2.0 && Math.abs(positionEval) > 0.3;
        boolean isGoodMove = centipawnLoss <= 30;

        return isComplexPosition && isGoodMove;
    }

    public String getClassificationDescription(MoveClassification classification) {
        switch (classification) {
            case BRILLIANT:
                return "An exceptional and creative move, often a sacrifice leading to advantage";
            case GREAT:
                return "An excellent move in a complex position";
            case BEST:
                return "The best move according to the engine";
            case EXCELLENT:
                return "A very good move with minimal evaluation loss";
            case GOOD:
                return "A reasonable move with small evaluation loss";
            case INACCURACY:
                return "A suboptimal move that slightly worsens the position";
            case MISTAKE:
                return "A poor move that significantly worsens the position";
            case BLUNDER:
                return "A very bad move that drastically worsens or loses the game";
            case BOOK:
                return "A theoretical opening move";
            case FORCED:
                return "The only reasonable move in the position";
            default:
                return "Unknown classification";
        }
    }

    public int getCentipawnLossThreshold(MoveClassification classification) {
        switch (classification) {
            case BEST:
            case EXCELLENT:
                return EXCELLENT_THRESHOLD;
            case GOOD:
                return GOOD_THRESHOLD;
            case INACCURACY:
                return INACCURACY_THRESHOLD;
            case MISTAKE:
                return MISTAKE_THRESHOLD;
            case BLUNDER:
                return BLUNDER_THRESHOLD;
            default:
                return 0;
        }
    }
}