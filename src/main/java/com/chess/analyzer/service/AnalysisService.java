package com.chess.analyzer.service;

import com.chess.analyzer.model.*;
import com.chess.analyzer.util.MoveClassifier;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.move.Move;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

// Service class for analyzing chess games
public class AnalysisService {
    private static final Logger logger = LoggerFactory.getLogger(AnalysisService.class);
    
    // Chess engine for position evaluation
    private final EngineService engineService;
    
    // Utility for classifying move quality
    private final MoveClassifier moveClassifier;
    
    // Parser for extracting moves from PGN
    private final PGNParser pgnParser;

    // Constructs AnalysisService with engine service
    public AnalysisService(EngineService engineService) {
        this.engineService = engineService;
        this.moveClassifier = new MoveClassifier();
        this.pgnParser = new PGNParser();
    }

    // Analyzes a complete chess game move-by-move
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

        for (int i = 0; i < moveList.size(); i++) {
            String sanMove = moveList.get(i);
            String fenBefore = board.getFen();
            Side sideToMove = board.getSideToMove();

            logger.debug("Analyzing move {}/{}: {}", i+1, moveList.size(), sanMove);

            try {
                // Get evaluation and best move before the move
                EngineService.EngineEvaluation evalBefore = engineService.analyzePositionFast(fenBefore);
                String bestMoveUci = evalBefore.getBestMove();
                logger.debug("Eval before: {}, Best move: {}", evalBefore.getEvaluationInPawns(), bestMoveUci);

                // Find and apply the played move
                Move playedMove = findMatchingMove(board, sanMove);
                if (playedMove == null) {
                    logger.error("Could not find legal move for: {} at position {}", sanMove, i);
                    logger.error("FEN: {}", fenBefore);
                    logger.error("Legal moves: {}", board.legalMoves());
                    continue;
                }

                // Get evaluation after the played move
                board.doMove(playedMove);
                String fenAfter = board.getFen();
                EngineService.EngineEvaluation evalAfterPlayed = engineService.analyzePositionFast(fenAfter);
                logger.debug("Eval after played move: {}", evalAfterPlayed.getEvaluationInPawns());

                // Calculate centipawn loss correctly:
                // Loss = (evaluation after best move) - (evaluation after played move)
                // We need to evaluate the position after the best move
                double evalAfterBestMove;

                if (bestMoveUci != null && !bestMoveUci.isEmpty()) {
                    // Create a copy of the board to test the best move
                    Board boardCopy = new Board();
                    boardCopy.loadFromFen(fenBefore);

                    // Find the best move by matching UCI notation
                    Move bestMove = null;
                    String bestMoveUciLower = bestMoveUci.toLowerCase().trim();
                    for (Move legalMove : boardCopy.legalMoves()) {
                        String moveUci = legalMove.toString().toLowerCase();
                        if (moveUci.equals(bestMoveUciLower)) {
                            bestMove = legalMove;
                            break;
                        }
                    }

                    if (bestMove != null) {
                        boardCopy.doMove(bestMove);
                        String fenAfterBest = boardCopy.getFen();
                        EngineService.EngineEvaluation evalAfterBest = engineService.analyzePositionFast(fenAfterBest);
                        evalAfterBestMove = evalAfterBest.getEvaluationInPawns();
                        logger.debug("Eval after best move: {}", evalAfterBestMove);
                    } else {
                        // Fallback: use the evaluation from before (engine's perspective)
                        evalAfterBestMove = evalBefore.getEvaluationInPawns();
                        logger.warn("Could not find best move {} in legal moves, using evalBefore", bestMoveUci);
                    }
                } else {
                    // No best move found, use evalBefore as fallback
                    evalAfterBestMove = evalBefore.getEvaluationInPawns();
                }

                // Both evaluations are from White's perspective
                // Centipawn loss = (evaluation after best move) - (evaluation after played move)
                // Both should be from the mover's perspective

                // For White: positive eval = good, so loss = bestEval - playedEval
                // For Black: positive eval = bad (good for White), so we negate
                // Loss from Black's perspective = (-bestEval) - (-playedEval) = playedEval - bestEval

                double evalAfterBestFromMover;
                double evalAfterPlayedFromMover;

                if (sideToMove == Side.WHITE) {
                    // For White: evaluations are from White's perspective
                    evalAfterBestFromMover = evalAfterBestMove;
                    evalAfterPlayedFromMover = evalAfterPlayed.getEvaluationInPawns();
                } else {
                    // For Black: negate to convert from White's to Black's perspective
                    evalAfterBestFromMover = -evalAfterBestMove;
                    evalAfterPlayedFromMover = -evalAfterPlayed.getEvaluationInPawns();
                }

                // Calculate centipawn loss: difference between best move and played move
                // Positive loss means the played move was worse than the best move
                int centipawnLoss = (int)((evalAfterBestFromMover - evalAfterPlayedFromMover) * 100);
                if (centipawnLoss < 0) centipawnLoss = 0;

                logger.debug("Centipawn loss: {}", centipawnLoss);

                // Calculate position evaluation before move from mover's perspective
                // This is used for move classification (book moves, brilliant moves, etc.)
                double positionEvalBeforeMove = sideToMove == Side.WHITE ?
                        evalBefore.getEvaluationInPawns() : -evalBefore.getEvaluationInPawns();

                // Create analyzed move
                com.chess.analyzer.model.Move analyzedMove = new com.chess.analyzer.model.Move();
                analyzedMove.setGameId(game.getGameId());
                analyzedMove.setMoveNumber((i / 2) + 1);
                analyzedMove.setPlayerColor(sideToMove == Side.WHITE ? PlayerColor.WHITE : PlayerColor.BLACK);
                analyzedMove.setMoveNotation(sanMove);
                analyzedMove.setFenBefore(fenBefore);
                analyzedMove.setFenAfter(fenAfter);
                analyzedMove.setEvaluationBefore(evalBefore.getEvaluationInPawns());
                analyzedMove.setEvaluationAfter(evalAfterPlayed.getEvaluationInPawns());
                analyzedMove.setBestMove(evalBefore.getBestMove());
                analyzedMove.setCentipawnLoss(centipawnLoss);

                // Classify the move
                MoveClassification classification = moveClassifier.classifyMove(
                        centipawnLoss,
                        evalBefore.getBestMove(),
                        sanMove,
                        positionEvalBeforeMove
                );
                analyzedMove.setClassification(classification);

                // Detect special move types
                analyzedMove.setCapture(sanMove.contains("x"));
                analyzedMove.setCheck(board.isKingAttacked());
                analyzedMove.setCastle(sanMove.toLowerCase().contains("o-o"));

                analyzedMoves.add(analyzedMove);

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

        // Calculate accuracies using the NEW CHESS.COM FORMULA
        double whiteAccuracy = calculateAccuracy(analyzedMoves, PlayerColor.WHITE);
        double blackAccuracy = calculateAccuracy(analyzedMoves, PlayerColor.BLACK);

        game.setWhiteAccuracy(whiteAccuracy);
        game.setBlackAccuracy(blackAccuracy);

        // Estimate ratings
        int whiteRating = estimateRating(analyzedMoves, PlayerColor.WHITE);
        int blackRating = estimateRating(analyzedMoves, PlayerColor.BLACK);

        game.setEstimatedWhiteRating(whiteRating);
        game.setEstimatedBlackRating(blackRating);

        logger.info("Analysis complete - White: {}% (~{}) | Black: {}% (~{})",
                String.format("%.1f", whiteAccuracy), whiteRating,
                String.format("%.1f", blackAccuracy), blackRating);
    }

    // Calculate accuracy using Chess.com formula
    private double calculateAccuracy(List<com.chess.analyzer.model.Move> moves, PlayerColor color) {
        List<com.chess.analyzer.model.Move> playerMoves = moves.stream()
                .filter(m -> m.getPlayerColor() == color)
                .filter(m -> m.getCentipawnLoss() != null)
                .collect(Collectors.toList());

        if (playerMoves.isEmpty()) {
            return 0.0;
        }

        double totalAccuracy = 0.0;

        for (com.chess.analyzer.model.Move move : playerMoves) {
            int cpLoss = move.getCentipawnLoss();

            // Chess.com accuracy formula per move:
            // accuracy = 103.1668 * e^(-0.04354 * cpLoss) - 3.1669

            double moveAccuracy;
            if (cpLoss == 0) {
                moveAccuracy = 100.0; // Perfect move
            } else if (cpLoss >= 500) {
                moveAccuracy = 0.0; // Massive blunder
            } else {
                // Chess.com exponential decay formula
                moveAccuracy = 103.1668 * Math.exp(-0.04354 * cpLoss) - 3.1669;

                // Clamp to valid range
                moveAccuracy = Math.max(0, Math.min(100, moveAccuracy));
            }

            totalAccuracy += moveAccuracy;

            logger.trace("Move {} ({}cp loss): {:.1f}% accuracy",
                    move.getMoveNotation(), cpLoss, moveAccuracy);
        }

        // Average accuracy across all moves
        double finalAccuracy = totalAccuracy / playerMoves.size();

        // Round to 1 decimal place
        return Math.round(finalAccuracy * 10) / 10.0;
    }

    // Improved rating estimation based on move quality
    private int estimateRating(List<com.chess.analyzer.model.Move> moves, PlayerColor color) {
        List<com.chess.analyzer.model.Move> playerMoves = moves.stream()
                .filter(m -> m.getPlayerColor() == color)
                .collect(Collectors.toList());

        if (playerMoves.isEmpty()) {
            return 1200; // Default
        }

        int baseRating = 2000;
        int blunders = 0, mistakes = 0, inaccuracies = 0, excellent = 0, brilliant = 0;
        double totalCpLoss = 0;

        for (com.chess.analyzer.model.Move move : playerMoves) {
            MoveClassification classification = move.getClassification();
            Integer cpLoss = move.getCentipawnLoss();

            if (cpLoss != null) {
                totalCpLoss += cpLoss;
            }

            if (classification == MoveClassification.BLUNDER) blunders++;
            else if (classification == MoveClassification.MISTAKE) mistakes++;
            else if (classification == MoveClassification.INACCURACY) inaccuracies++;
            else if (classification == MoveClassification.EXCELLENT) excellent++;
            else if (classification == MoveClassification.BRILLIANT) brilliant++;
        }

        double avgCpLoss = totalCpLoss / playerMoves.size();
        int moveCount = playerMoves.size();

        // Base rating adjustment
        int rating = baseRating;

        // Penalty for average centipawn loss
        rating -= (int)(avgCpLoss * 3.5);

        // Penalties for bad moves (percentage-based)
        if (moveCount > 0) {
            rating -= (int)((double)blunders / moveCount * 600);
            rating -= (int)((double)mistakes / moveCount * 350);
            rating -= (int)((double)inaccuracies / moveCount * 180);
        }

        // Bonus for good moves
        rating += excellent * 15;
        rating += brilliant * 40;

        // Clamp rating to realistic range
        if (rating < 400) rating = 400;
        if (rating > 3200) rating = 3200;

        // Round to nearest 50
        return (rating / 50) * 50;
    }

    // Simple but robust move finder - tries multiple matching strategies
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
}