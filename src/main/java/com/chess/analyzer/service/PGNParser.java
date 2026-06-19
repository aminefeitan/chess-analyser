package com.chess.analyzer.service;

import com.github.bhlangonijr.chesslib.game.Game;
import com.github.bhlangonijr.chesslib.pgn.PgnHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

// Service class for parsing PGN (Portable Game Notation) files
public class PGNParser {

    private static final Logger logger = LoggerFactory.getLogger(PGNParser.class);

    // Supported date format patterns for parsing game dates
    private static final DateTimeFormatter[] DATE_FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy.MM.dd"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd")
    };

    // Parses PGN text into a Game object with metadata
    public com.chess.analyzer.model.Game parsePGN(String pgnText) throws Exception {

        // Chesslib requires a file — create temporary PGN
        File temp = File.createTempFile("pgn_", ".pgn");
        try {
            try (FileWriter writer = new FileWriter(temp)) {
                writer.write(pgnText);
            }

            PgnHolder holder = new PgnHolder(temp.getAbsolutePath());
            holder.loadPgn();

            if (holder.getGames().isEmpty()) {
                throw new IllegalArgumentException("No valid PGN game found");
            }

            Game libGame = holder.getGames().get(0);
            com.chess.analyzer.model.Game game = new com.chess.analyzer.model.Game();

            // Extract player names - getWhitePlayer() and getBlackPlayer() return Player objects
            game.setWhitePlayer(libGame.getWhitePlayer() != null ?
                    libGame.getWhitePlayer().getName() : "Unknown");
            game.setBlackPlayer(libGame.getBlackPlayer() != null ?
                    libGame.getBlackPlayer().getName() : "Unknown");

            // Extract event and site information
            game.setEvent(libGame.getRound() != null && libGame.getRound().getEvent() != null ?
                    libGame.getRound().getEvent().getName() : "Casual Game");
            game.setSite(libGame.getRound() != null && libGame.getRound().getEvent() != null ?
                    libGame.getRound().getEvent().getSite() : "?");

            // Extract other properties
            game.setResult(libGame.getResult() != null ? libGame.getResult().getDescription() : "*");
            game.setEcoCode(libGame.getEco() != null ? libGame.getEco().toString() : null);
            game.setOpeningName(libGame.getOpening() != null ? libGame.getOpening() : null);

            // Extract TimeControl from metadata
            Map<String, String> metadata = extractMetadata(pgnText);
            game.setTimeControl(metadata.get("TimeControl"));

            // Elo ratings
            parseRatings(libGame, game);

            // Date - use getDate() method
            if (libGame.getDate() != null && !libGame.getDate().equals("????.??.??")) {
                game.setGameDate(parseDate(libGame.getDate()));
            }

            game.setPgnText(pgnText);
            game.setTotalMoves(libGame.getHalfMoves().size());

            logger.info("Parsed: {} vs {} ({} moves)",
                    game.getWhitePlayer(),
                    game.getBlackPlayer(),
                    game.getTotalMoves()
            );

            return game;
        } finally {
            // Clean up temp file
            if (temp.exists()) {
                temp.delete();
            }
        }
    }

    // Extracts a list of moves in SAN (Standard Algebraic Notation) from PGN text
    public List<String> getMoveList(String pgnText) {
        File temp = null;
        try {
            // Create temporary file for chesslib
            temp = File.createTempFile("pgn_moves_", ".pgn");
            try (FileWriter writer = new FileWriter(temp)) {
                writer.write(pgnText);
            }

            PgnHolder holder = new PgnHolder(temp.getAbsolutePath());
            holder.loadPgn();

            if (holder.getGames().isEmpty()) {
                logger.warn("No games found in PGN");
                return new ArrayList<>();
            }

            Game libGame = holder.getGames().get(0);
            List<String> moveList = new ArrayList<>();

            // Get all half moves and convert to SAN notation
            for (com.github.bhlangonijr.chesslib.move.Move move : libGame.getHalfMoves()) {
                String san = move.toString();
                if (san != null && !san.isEmpty()) {
                    moveList.add(san);
                    logger.debug("Extracted move: {}", san);
                }
            }

            logger.info("Extracted {} moves from PGN", moveList.size());

            // Debug: print first few moves
            if (!moveList.isEmpty()) {
                int showCount = Math.min(5, moveList.size());
                logger.info("First {} moves: {}", showCount,
                        moveList.subList(0, showCount));
            }

            return moveList;

        } catch (Exception e) {
            logger.error("Failed to extract moves from PGN: {}", e.getMessage(), e);
            return new ArrayList<>();
        } finally {
            // Clean up temp file
            if (temp != null && temp.exists()) {
                boolean deleted = temp.delete();
                if (!deleted) {
                    logger.warn("Could not delete temp file: {}", temp.getAbsolutePath());
                }
            }
        }
    }

    // Parses and extracts Elo ratings from chesslib Game object
    private void parseRatings(Game game, com.chess.analyzer.model.Game parsedGame) {
        try {
            // Get Elo from Player objects
            if (game.getWhitePlayer() != null && game.getWhitePlayer().getElo() > 0) {
                parsedGame.setWhiteRating(game.getWhitePlayer().getElo());
            }
        } catch (Exception e) {
            logger.warn("WhiteElo parse error");
        }

        try {
            if (game.getBlackPlayer() != null && game.getBlackPlayer().getElo() > 0) {
                parsedGame.setBlackRating(game.getBlackPlayer().getElo());
            }
        } catch (Exception e) {
            logger.warn("BlackElo parse error");
        }
    }

    // Attempts to parse a date string using multiple format patterns
    private LocalDate parseDate(String dateStr) {
        for (DateTimeFormatter f : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(dateStr, f);
            } catch (DateTimeParseException ignored) {}
        }
        logger.warn("Date parse failed: " + dateStr);
        return null;
    }

    // Validates whether PGN text can be successfully parsed
    public boolean validatePGN(String pgnText) {
        File temp = null;
        try {
            temp = File.createTempFile("pgn_validate_", ".pgn");
            try (FileWriter writer = new FileWriter(temp)) {
                writer.write(pgnText);
            }

            PgnHolder holder = new PgnHolder(temp.getAbsolutePath());
            holder.loadPgn();

            return !holder.getGames().isEmpty();

        } catch (Exception e) {
            logger.error("PGN validation failed", e);
            return false;
        } finally {
            if (temp != null && temp.exists()) {
                temp.delete();
            }
        }
    }

    // Extracts metadata tags from PGN text
    public Map<String, String> extractMetadata(String pgnText) {
        Map<String, String> metadata = new HashMap<>();

        for (String line : pgnText.split("\n")) {
            line = line.trim();
            if (line.startsWith("[") && line.endsWith("]")) {
                int space = line.indexOf(' ');
                if (space > 0) {
                    String key = line.substring(1, space);
                    String val = line.substring(space + 1, line.length() - 1)
                            .replace("\"", "").trim();
                    metadata.put(key, val);
                }
            }
        }
        return metadata;
    }
}