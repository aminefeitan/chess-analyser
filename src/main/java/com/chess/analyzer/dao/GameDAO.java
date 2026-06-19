package com.chess.analyzer.dao;

import com.chess.analyzer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Data Access Object for chess games and moves
public class GameDAO {
    private static final Logger logger = LoggerFactory.getLogger(GameDAO.class);
    
    // Database connection instance
    private final DatabaseConnection dbConnection;

    // Constructs GameDAO with database connection instance
    public GameDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    // Saves a game to the database and returns the generated game ID
    public int saveGame(Game game) throws SQLException {
        String sql = "INSERT INTO games (white_player, black_player, white_rating, black_rating, " +
                "result, event, site, game_date, pgn_text, white_accuracy, black_accuracy, " +
                "estimated_white_rating, estimated_black_rating, total_moves, opening_name, " +
                "eco_code, time_control) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, game.getWhitePlayer());
            stmt.setString(2, game.getBlackPlayer());
            setIntOrNull(stmt, 3, game.getWhiteRating());
            setIntOrNull(stmt, 4, game.getBlackRating());
            stmt.setString(5, game.getResult());
            stmt.setString(6, game.getEvent());
            stmt.setString(7, game.getSite());
            stmt.setDate(8, game.getGameDate() != null ? Date.valueOf(game.getGameDate()) : null);
            stmt.setString(9, game.getPgnText());
            setDoubleOrNull(stmt, 10, game.getWhiteAccuracy());
            setDoubleOrNull(stmt, 11, game.getBlackAccuracy());
            setIntOrNull(stmt, 12, game.getEstimatedWhiteRating());
            setIntOrNull(stmt, 13, game.getEstimatedBlackRating());
            setIntOrNull(stmt, 14, game.getTotalMoves());
            stmt.setString(15, game.getOpeningName());
            stmt.setString(16, game.getEcoCode());
            stmt.setString(17, game.getTimeControl());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating game failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    int gameId = generatedKeys.getInt(1);
                    game.setGameId(gameId);
                    logger.info("Game saved with ID: {}", gameId);
                    return gameId;
                } else {
                    throw new SQLException("Creating game failed, no ID obtained.");
                }
            }
        }
    }

    // Saves a batch of moves to the database using batch insertion
    public void saveMoves(List<Move> moves) throws SQLException {
        String sql = "INSERT INTO moves (game_id, move_number, player_color, move_notation, " +
                "fen_before, fen_after, evaluation_before, evaluation_after, best_move, " +
                "move_classification, centipawn_loss, time_spent, is_capture, is_check, is_castle) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            conn.setAutoCommit(false);

            for (Move move : moves) {
                stmt.setInt(1, move.getGameId());
                stmt.setInt(2, move.getMoveNumber());
                stmt.setString(3, move.getPlayerColor().toString());
                stmt.setString(4, move.getMoveNotation());
                stmt.setString(5, move.getFenBefore());
                stmt.setString(6, move.getFenAfter());
                setDoubleOrNull(stmt, 7, move.getEvaluationBefore());
                setDoubleOrNull(stmt, 8, move.getEvaluationAfter());
                stmt.setString(9, move.getBestMove());
                stmt.setString(10, move.getClassification() != null ?
                        move.getClassification().toString() : null);
                setIntOrNull(stmt, 11, move.getCentipawnLoss());
                setIntOrNull(stmt, 12, move.getTimeSpent());
                stmt.setBoolean(13, move.isCapture());
                stmt.setBoolean(14, move.isCheck());
                stmt.setBoolean(15, move.isCastle());

                stmt.addBatch();
            }

            stmt.executeBatch();
            conn.commit();
            logger.info("Saved {} moves", moves.size());

        } catch (SQLException e) {
            logger.error("Error saving moves", e);
            throw e;
        }
    }

    // Retrieves a game by its ID
    public Game getGameById(int gameId) throws SQLException {
        String sql = "SELECT * FROM games WHERE game_id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, gameId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return extractGameFromResultSet(rs);
            }
            return null;
        }
    }

    /**
     * Retrieves all games from the database, ordered by analysis date (newest first).
     * 
     * @return List of all games
     * @throws SQLException if query fails
     */
    public List<Game> getAllGames() throws SQLException {
        String sql = "SELECT * FROM games ORDER BY analysis_date DESC";
        List<Game> games = new ArrayList<>();

        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                games.add(extractGameFromResultSet(rs));
            }
        }
        return games;
    }

    // Searches for games by player name (matches white or black player)
    public List<Game> searchGames(String playerName) throws SQLException {
        String sql = "SELECT * FROM games WHERE white_player LIKE ? OR black_player LIKE ? " +
                "ORDER BY analysis_date DESC";
        List<Game> games = new ArrayList<>();

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String searchPattern = "%" + playerName + "%";
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                games.add(extractGameFromResultSet(rs));
            }
        }
        return games;
    }

    // Retrieves all moves for a specific game
    public List<Move> getMovesForGame(int gameId) throws SQLException {
        String sql = "SELECT * FROM moves WHERE game_id = ? ORDER BY move_number, player_color";
        List<Move> moves = new ArrayList<>();

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, gameId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                moves.add(extractMoveFromResultSet(rs));
            }
        }
        return moves;
    }

    // Deletes a game and all its associated moves (cascade delete)
    public void deleteGame(int gameId) throws SQLException {
        String sql = "DELETE FROM games WHERE game_id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, gameId);
            int affected = stmt.executeUpdate();
            logger.info("Deleted game {} ({} rows affected)", gameId, affected);
        }
    }

    // Updates player statistics based on game results using UPSERT
    public void updatePlayerStatistics(String playerName, Game game, boolean isWhite)
            throws SQLException {
        // SQLite uses different syntax for UPSERT
        String sql = """
        INSERT INTO player_statistics (player_name, total_games, wins, losses, draws, avg_accuracy, avg_estimated_rating) 
        VALUES (?, 1, ?, ?, ?, ?, ?)
        ON CONFLICT(player_name) DO UPDATE SET
            total_games = total_games + 1,
            wins = wins + ?,
            losses = losses + ?,
            draws = draws + ?,
            avg_accuracy = ((avg_accuracy * (total_games - 1)) + ?) / total_games,
            avg_estimated_rating = ((avg_estimated_rating * (total_games - 1)) + ?) / total_games,
            last_updated = CURRENT_TIMESTAMP
        """;

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            int wins = 0, losses = 0, draws = 0;
            String result = game.getResult();

            if (result != null) {
                if (result.equals("1-0") && isWhite || result.equals("0-1") && !isWhite) wins = 1;
                else if (result.equals("1-0") && !isWhite || result.equals("0-1") && isWhite) losses = 1;
                else if (result.equals("1/2-1/2")) draws = 1;
            }

            Double accuracy = isWhite ? game.getWhiteAccuracy() : game.getBlackAccuracy();
            Integer rating = isWhite ? game.getEstimatedWhiteRating() : game.getEstimatedBlackRating();

            stmt.setString(1, playerName);
            stmt.setInt(2, wins);
            stmt.setInt(3, losses);
            stmt.setInt(4, draws);
            setDoubleOrNull(stmt, 5, accuracy);
            setIntOrNull(stmt, 6, rating);
            stmt.setInt(7, wins);
            stmt.setInt(8, losses);
            stmt.setInt(9, draws);
            setDoubleOrNull(stmt, 10, accuracy);
            setIntOrNull(stmt, 11, rating);

            stmt.executeUpdate();
        }
    }

    // Extracts a Game object from a ResultSet row
    private Game extractGameFromResultSet(ResultSet rs) throws SQLException {
        Game game = new Game();
        game.setGameId(rs.getInt("game_id"));
        game.setWhitePlayer(rs.getString("white_player"));
        game.setBlackPlayer(rs.getString("black_player"));
        game.setWhiteRating(getIntOrNull(rs, "white_rating"));
        game.setBlackRating(getIntOrNull(rs, "black_rating"));
        game.setResult(rs.getString("result"));
        game.setEvent(rs.getString("event"));
        game.setSite(rs.getString("site"));

        // Parse game_date - SQLite stores as TEXT
        String gameDateStr = rs.getString("game_date");
        if (gameDateStr != null && !gameDateStr.isEmpty()) {
            try {
                game.setGameDate(java.time.LocalDate.parse(gameDateStr));
            } catch (Exception e) {
                game.setGameDate(null);
            }
        } else {
            game.setGameDate(null);
        }

        game.setPgnText(rs.getString("pgn_text"));
        game.setWhiteAccuracy(getDoubleOrNull(rs, "white_accuracy"));
        game.setBlackAccuracy(getDoubleOrNull(rs, "black_accuracy"));
        game.setEstimatedWhiteRating(getIntOrNull(rs, "estimated_white_rating"));
        game.setEstimatedBlackRating(getIntOrNull(rs, "estimated_black_rating"));
        game.setTotalMoves(getIntOrNull(rs, "total_moves"));
        game.setOpeningName(rs.getString("opening_name"));
        game.setEcoCode(rs.getString("eco_code"));
        game.setTimeControl(rs.getString("time_control"));

        // Parse analysis_date - SQLite CURRENT_TIMESTAMP format: "yyyy-MM-dd HH:mm:ss"
        String analysisDateStr = rs.getString("analysis_date");
        if (analysisDateStr != null && !analysisDateStr.isEmpty()) {
            try {
                java.time.format.DateTimeFormatter formatter = 
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                game.setAnalysisDate(java.time.LocalDateTime.parse(analysisDateStr, formatter));
            } catch (Exception e) {
                game.setAnalysisDate(java.time.LocalDateTime.now());
            }
        } else {
            game.setAnalysisDate(java.time.LocalDateTime.now());
        }

        return game;
    }

    // Extracts a Move object from a ResultSet row
    private Move extractMoveFromResultSet(ResultSet rs) throws SQLException {
        Move move = new Move();
        move.setMoveId(rs.getInt("move_id"));
        move.setGameId(rs.getInt("game_id"));
        move.setMoveNumber(rs.getInt("move_number"));
        move.setPlayerColor(PlayerColor.valueOf(rs.getString("player_color").toUpperCase()));
        move.setMoveNotation(rs.getString("move_notation"));
        move.setFenBefore(rs.getString("fen_before"));
        move.setFenAfter(rs.getString("fen_after"));
        move.setEvaluationBefore(getDoubleOrNull(rs, "evaluation_before"));
        move.setEvaluationAfter(getDoubleOrNull(rs, "evaluation_after"));
        move.setBestMove(rs.getString("best_move"));

        String classification = rs.getString("move_classification");
        if (classification != null) {
            move.setClassification(MoveClassification.valueOf(classification.toUpperCase()));
        }

        move.setCentipawnLoss(getIntOrNull(rs, "centipawn_loss"));
        move.setTimeSpent(getIntOrNull(rs, "time_spent"));
        move.setCapture(rs.getBoolean("is_capture"));
        move.setCheck(rs.getBoolean("is_check"));
        move.setCastle(rs.getBoolean("is_castle"));

        return move;
    }

    // Sets an Integer parameter or NULL in PreparedStatement
    private void setIntOrNull(PreparedStatement stmt, int index, Integer value) throws SQLException {
        if (value != null) {
            stmt.setInt(index, value);
        } else {
            stmt.setNull(index, Types.INTEGER);
        }
    }

    // Sets a Double parameter or NULL in PreparedStatement
    private void setDoubleOrNull(PreparedStatement stmt, int index, Double value) throws SQLException {
        if (value != null) {
            stmt.setDouble(index, value);
        } else {
            stmt.setNull(index, Types.DOUBLE);
        }
    }

    // Gets an Integer value from ResultSet, or null if NULL
    private Integer getIntOrNull(ResultSet rs, String columnName) throws SQLException {
        int value = rs.getInt(columnName);
        return rs.wasNull() ? null : value;
    }

    // Gets a Double value from ResultSet, or null if NULL
    private Double getDoubleOrNull(ResultSet rs, String columnName) throws SQLException {
        double value = rs.getDouble(columnName);
        return rs.wasNull() ? null : value;
    }
}