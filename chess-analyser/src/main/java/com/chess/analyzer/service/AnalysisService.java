package com.chess.analyzer.service;

import com.chess.analyzer.model.*;
import com.chess.analyzer.util.MoveClassifier;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Square;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.move.Move;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class AnalysisService {
    private static final Logger logger = LoggerFactory.getLogger(AnalysisService.class);
    private final EngineService engineService;
    private final MoveClassifier moveClassifier;
    private final PGNParser pgnParser;

    public AnalysisService(EngineService engineService) {
        this.engineService = engineService;
        this.moveClassifier = new MoveClassifier();
        this.pgnParser = new PGNParser();
    }

    public void analyzeGame(com.chess.analyzer.model.Game game, Consumer<Integer> progressCallback)
            throws Exception {
        logger.info("Starting game analysis for game: {} vs {}",
                game.getWhitePlayer(), game.getBlackPlayer());

        // Extract moves from PGN
        List<String> moveList = pgnParser.getMoveList(game.getPgnText());

        if (moveList.isEmpty()) {
            throw new IllegalArgumentException("No moves found in PGN");
        }

        logger.info("Found {} moves to analyze", moveList.size());

        Board board = new Board();
        List<com.chess.analyzer.model.Move> analyzedMoves = new ArrayList<>();

        int totalMoves = moveList.size();
        AtomicInteger currentMoveNum = new AtomicInteger(0);

        double whiteCentipawnLossTotal = 0;
        double blackCentipawnLossTotal = 0;
        int whiteMoveCount = 0;
        int blackMoveCount = 0;

        for (int i = 0; i < moveList.size(); i++) {
            String sanMove = moveList.get(i);
            String fenBefore = board.getFen();
            Side sideToMove = board.getSideToMove();

            logger.debug("Analyzing move {}/{}: {}", i+1, moveList.size(), sanMove);

            try {
                // Get evaluation before move
                EngineService.EngineEvaluation evalBefore = engineService.analyzePositionFast(fenBefore);
                logger.debug("Eval before: {}", evalBefore.getEvaluationInPawns());

                // Find and apply the move
                Move move = findMatchingMove(board, sanMove);
                if (move == null) {
                    logger.error("Could not find legal move for: {} at position {}", sanMove, i);
                    logger.error("FEN: {}", fenBefore);
                    logger.error("Legal moves: {}", board.legalMoves());
                    continue;
                }

                board.doMove(move);
                String fenAfter = board.getFen();

                // Get evaluation after move
                EngineService.EngineEvaluation evalAfter = engineService.analyzePositionFast(fenAfter);
                logger.debug("Eval after: {}", evalAfter.getEvaluationInPawns());

                // Normalize evaluations from perspective of side that moved
                double normalizedEvalBefore = sideToMove == Side.WHITE ?
                        evalBefore.getEvaluationInPawns() : -evalBefore.getEvaluationInPawns();
                double normalizedEvalAfter = sideToMove == Side.WHITE ?
                        -evalAfter.getEvaluationInPawns() : evalAfter.getEvaluationInPawns();

                // Calculate centipawn loss
                int centipawnLoss = (int)((normalizedEvalBefore - normalizedEvalAfter) * 100);
                if (centipawnLoss < 0) centipawnLoss = 0;

                logger.debug("Centipawn loss: {}", centipawnLoss);

                // Create analyzed move
                com.chess.analyzer.model.Move analyzedMove = new com.chess.analyzer.model.Move();
                analyzedMove.setGameId(game.getGameId());
                analyzedMove.setMoveNumber((i / 2) + 1);
                analyzedMove.setPlayerColor(sideToMove == Side.WHITE ? PlayerColor.WHITE : PlayerColor.BLACK);
                analyzedMove.setMoveNotation(sanMove);
                analyzedMove.setFenBefore(fenBefore);
                analyzedMove.setFenAfter(fenAfter);
                analyzedMove.setEvaluationBefore(evalBefore.getEvaluationInPawns());
                analyzedMove.setEvaluationAfter(evalAfter.getEvaluationInPawns());
                analyzedMove.setBestMove(evalBefore.getBestMove());
                analyzedMove.setCentipawnLoss(centipawnLoss);

                // Classify the move
                MoveClassification classification = moveClassifier.classifyMove(
                        centipawnLoss,
                        evalBefore.getBestMove(),
                        sanMove,
                        normalizedEvalBefore
                );
                analyzedMove.setClassification(classification);

                // Detect special move types
                analyzedMove.setCapture(sanMove.contains("x"));
                analyzedMove.setCheck(board.isKingAttacked());
                analyzedMove.setCastle(sanMove.toLowerCase().contains("o-o"));

                analyzedMoves.add(analyzedMove);

                // Track centipawn losses
                if (sideToMove == Side.WHITE) {
                    whiteCentipawnLossTotal += centipawnLoss;
                    whiteMoveCount++;
                } else {
                    blackCentipawnLossTotal += centipawnLoss;
                    blackMoveCount++;
                }

                logger.debug("Move {}: {} - {} (loss: {}cp)",
                        i + 1, sanMove, classification, centipawnLoss);

            } catch (Exception e) {
                logger.error("Error processing move {} at index {}: {}", sanMove, i, e.getMessage(), e);
                // Don't continue - this will cause board state issues
                break;
            }

            // Update progress
            currentMoveNum.incrementAndGet();
            if (progressCallback != null) {
                int progress = (int)((currentMoveNum.get() * 100.0) / totalMoves);
                progressCallback.accept(progress);
            }
        }

        if (analyzedMoves.isEmpty()) {
            throw new Exception("No moves were successfully analyzed. Check logs for details.");
        }

        game.setMoves(analyzedMoves);

        // Calculate accuracies
        double whiteAccuracy = calculateAccuracy(whiteCentipawnLossTotal, whiteMoveCount);
        double blackAccuracy = calculateAccuracy(blackCentipawnLossTotal, blackMoveCount);

        game.setWhiteAccuracy(whiteAccuracy);
        game.setBlackAccuracy(blackAccuracy);

        // Estimate ratings
        int whiteRating = estimateRating(
                whiteMoveCount > 0 ? whiteCentipawnLossTotal / whiteMoveCount : 0,
                analyzedMoves, true);
        int blackRating = estimateRating(
                blackMoveCount > 0 ? blackCentipawnLossTotal / blackMoveCount : 0,
                analyzedMoves, false);

        game.setEstimatedWhiteRating(whiteRating);
        game.setEstimatedBlackRating(blackRating);

        logger.info("Analysis complete - White: {}% ({}) | Black: {}% ({})",
                String.format("%.1f", whiteAccuracy), whiteRating,
                String.format("%.1f", blackAccuracy), blackRating);
    }

    /**
     * Simple but robust move finder - tries multiple matching strategies
     */
    private Move findMatchingMove(Board board, String san) {
        String cleanSan = san.replaceAll("[+#!?]", "").trim();
        List<Move> legalMoves = board.legalMoves();

        logger.debug("Looking for move: '{}' among {} legal moves", cleanSan, legalMoves.size());

        // Strategy 1: Direct string match (works for UCI notation from chesslib)
        for (Move move : legalMoves) {
            String moveStr = move.toString().replaceAll("[+#!?]", "");
            if (moveStr.equalsIgnoreCase(cleanSan)) {
                logger.debug("Found direct match: {}", move);
                return move;
            }
        }

        // Strategy 2: Match by destination square (for pawn moves like "e4")
        if (cleanSan.matches("[a-h][1-8]")) {
            String destSquare = cleanSan.toLowerCase();
            for (Move move : legalMoves) {
                if (move.getTo().toString().toLowerCase().equals(destSquare)) {
                    // Make sure it's a pawn move
                    Piece piece = board.getPiece(move.getFrom());
                    if (piece.getPieceType().toString().equals("PAWN")) {
                        logger.debug("Found pawn move match: {}", move);
                        return move;
                    }
                }
            }
        }

        // Strategy 3: Match piece + destination (like "Nf3", "Bxe5")
        if (cleanSan.length() >= 3) {
            char pieceChar = cleanSan.charAt(0);
            String dest = cleanSan.substring(cleanSan.length() - 2).toLowerCase();

            for (Move move : legalMoves) {
                if (move.getTo().toString().toLowerCase().equals(dest)) {
                    Piece piece = board.getPiece(move.getFrom());
                    String pieceType = piece.getPieceType().toString();

                    // Match piece type
                    boolean pieceMatches = false;
                    switch (Character.toUpperCase(pieceChar)) {
                        case 'N': pieceMatches = pieceType.equals("KNIGHT"); break;
                        case 'B': pieceMatches = pieceType.equals("BISHOP"); break;
                        case 'R': pieceMatches = pieceType.equals("ROOK"); break;
                        case 'Q': pieceMatches = pieceType.equals("QUEEN"); break;
                        case 'K': pieceMatches = pieceType.equals("KING"); break;
                    }

                    if (pieceMatches) {
                        // Check disambiguation if present
                        if (cleanSan.length() >= 4 && !cleanSan.contains("x")) {
                            char disambig = cleanSan.charAt(1);
                            String fromSquare = move.getFrom().toString().toLowerCase();

                            if (Character.isLetter(disambig)) {
                                // File disambiguation
                                if (fromSquare.charAt(0) != Character.toLowerCase(disambig)) {
                                    continue;
                                }
                            } else if (Character.isDigit(disambig)) {
                                // Rank disambiguation
                                if (fromSquare.charAt(1) != disambig) {
                                    continue;
                                }
                            }
                        }

                        logger.debug("Found piece move match: {}", move);
                        return move;
                    }
                }
            }
        }

        // Strategy 4: Castling
        if (cleanSan.matches("[Oo0]-[Oo0](-[Oo0])?")) {
            boolean kingside = !cleanSan.contains("O-O-O") && !cleanSan.contains("0-0-0");

            for (Move move : legalMoves) {
                Piece piece = board.getPiece(move.getFrom());
                if (piece.getPieceType().toString().equals("KING")) {
                    int fromFile = move.getFrom().getFile().ordinal();
                    int toFile = move.getTo().getFile().ordinal();
                    int fileDiff = Math.abs(toFile - fromFile);

                    // King moves 2 squares for castling
                    if (fileDiff == 2) {
                        if (kingside && toFile > fromFile) {
                            logger.debug("Found kingside castling: {}", move);
                            return move;
                        }
                        if (!kingside && toFile < fromFile) {
                            logger.debug("Found queenside castling: {}", move);
                            return move;
                        }
                    }
                }
            }
        }

        // Strategy 5: Pawn capture (like "exd5")
        if (cleanSan.matches("[a-h]x[a-h][1-8]")) {
            char fromFile = cleanSan.charAt(0);
            String dest = cleanSan.substring(2).toLowerCase();

            for (Move move : legalMoves) {
                if (move.getTo().toString().toLowerCase().equals(dest)) {
                    Piece piece = board.getPiece(move.getFrom());
                    String fromSquare = move.getFrom().toString().toLowerCase();

                    if (piece.getPieceType().toString().equals("PAWN") &&
                            fromSquare.charAt(0) == fromFile) {
                        logger.debug("Found pawn capture match: {}", move);
                        return move;
                    }
                }
            }
        }

        logger.error("Could not find matching move for SAN: {}", cleanSan);
        return null;
    }

    private double calculateAccuracy(double totalCentipawnLoss, int moveCount) {
        if (moveCount == 0) return 100.0;

        double avgLoss = totalCentipawnLoss / moveCount;

        // Chess.com-like formula
        double accuracy = 103.1668 * Math.exp(-0.04354 * avgLoss) - 3.1669;

        if (accuracy < 0) accuracy = 0;
        if (accuracy > 100) accuracy = 100;

        return Math.round(accuracy * 10) / 10.0;
    }

    private int estimateRating(double avgCentipawnLoss, List<com.chess.analyzer.model.Move> moves,
                               boolean isWhite) {
        int baseRating = 2000;
        int blunders = 0, mistakes = 0, inaccuracies = 0, brilliant = 0;

        for (com.chess.analyzer.model.Move move : moves) {
            if ((isWhite && move.getPlayerColor() == PlayerColor.WHITE) ||
                    (!isWhite && move.getPlayerColor() == PlayerColor.BLACK)) {

                MoveClassification classification = move.getClassification();
                if (classification == MoveClassification.BLUNDER) blunders++;
                else if (classification == MoveClassification.MISTAKE) mistakes++;
                else if (classification == MoveClassification.INACCURACY) inaccuracies++;
                else if (classification == MoveClassification.BRILLIANT) brilliant++;
            }
        }

        int moveCount = (moves.size() + 1) / 2;
        int rating = baseRating;

        rating -= (int)(avgCentipawnLoss * 4);

        if (moveCount > 0) {
            rating -= (int)((double)blunders / moveCount * 500);
            rating -= (int)((double)mistakes / moveCount * 300);
            rating -= (int)((double)inaccuracies / moveCount * 150);
        }

        rating += brilliant * 30;

        if (rating < 400) rating = 400;
        if (rating > 3000) rating = 3000;

        return (rating / 50) * 50;
    }
}