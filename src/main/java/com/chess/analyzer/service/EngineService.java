package com.chess.analyzer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.concurrent.TimeUnit;

// Service class for communicating with Stockfish chess engine via UCI protocol
public class EngineService {
    private static final Logger logger = LoggerFactory.getLogger(EngineService.class);
    
    // The engine process
    private Process engineProcess;
    
    // Reader for engine output
    private BufferedReader reader;
    
    // Writer for sending commands to engine
    private BufferedWriter writer;
    
    // Path to Stockfish executable
    private String enginePath;
    
    // Time in milliseconds to analyze each position
    private int moveTime = 2000; // milliseconds
    
    // Whether engine is initialized and ready
    private boolean isReady = false;
    
    // Default timeout for engine responses in seconds
    private static final int DEFAULT_TIMEOUT_SECONDS = 30;
    
    // Timeout for analysis operations in seconds
    private static final int ANALYSIS_TIMEOUT_SECONDS = 60;

    // Constructs EngineService with path to Stockfish executable
    public EngineService(String enginePath) {
        this.enginePath = enginePath;
    }

    // Starts the chess engine process and initializes UCI protocol
    public void startEngine() throws IOException {
        logger.info("Starting chess engine at: {}", enginePath);
        ProcessBuilder pb = new ProcessBuilder(enginePath);
        pb.redirectErrorStream(true);
        engineProcess = pb.start();

        reader = new BufferedReader(new InputStreamReader(engineProcess.getInputStream()));
        writer = new BufferedWriter(new OutputStreamWriter(engineProcess.getOutputStream()));

        // Initialize UCI with timeout
        sendCommand("uci");
        waitForResponse("uciok", DEFAULT_TIMEOUT_SECONDS);

        // Set options (use parameters from Main class if needed)
        sendCommand("setoption name Threads value 4");
        sendCommand("setoption name Hash value 256");

        sendCommand("isready");
        waitForResponse("readyok", DEFAULT_TIMEOUT_SECONDS);

        isReady = true;
        logger.info("Engine initialized successfully");
    }

    // Analyzes a position using the configured move time
    public EngineEvaluation analyzePosition(String fen) throws IOException {
        if (!isReady) {
            throw new IllegalStateException("Engine not initialized");
        }

        sendCommand("position fen " + fen);
        sendCommand("go movetime " + moveTime);

        return parseEvaluation();
    }

    // Analyzes a position with a custom time limit
    public EngineEvaluation analyzePositionWithTime(String fen, int milliseconds) throws IOException {
        if (!isReady) {
            throw new IllegalStateException("Engine not initialized");
        }

        sendCommand("position fen " + fen);
        sendCommand("go movetime " + milliseconds);

        return parseEvaluation();
    }

    // Performs fast analysis with limited depth (depth 15, 500ms)
    public EngineEvaluation analyzePositionFast(String fen) throws IOException {
        if (!isReady) {
            throw new IllegalStateException("Engine not initialized");
        }

        sendCommand("position fen " + fen);
        sendCommand("go depth 15 movetime 500");  // Fast analysis

        return parseEvaluation();
    }

    // Parses engine output to extract evaluation data
    private EngineEvaluation parseEvaluation() throws IOException {
        EngineEvaluation eval = new EngineEvaluation();
        String line;
        long startTime = System.currentTimeMillis();
        long timeoutMillis = ANALYSIS_TIMEOUT_SECONDS * 1000L;

        while ((System.currentTimeMillis() - startTime) < timeoutMillis) {
            // Check if data is available to read
            if (!reader.ready()) {
                try {
                    Thread.sleep(10); // Small delay to avoid busy waiting
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Analysis interrupted");
                }
                continue;
            }
            
            line = reader.readLine();
            if (line == null) {
                break;
            }
            if (line.startsWith("info")) {
                // Parse evaluation score
                if (line.contains("score cp")) {
                    int cpIndex = line.indexOf("score cp") + 9;
                    String[] parts = line.substring(cpIndex).trim().split(" ");
                    try {
                        eval.setCentipawns(Integer.parseInt(parts[0]));
                    } catch (NumberFormatException e) {
                        logger.warn("Could not parse centipawn value from: {}", line);
                    }
                }

                // Parse mate score
                if (line.contains("score mate")) {
                    int mateIndex = line.indexOf("score mate") + 11;
                    String[] parts = line.substring(mateIndex).trim().split(" ");
                    try {
                        int mateIn = Integer.parseInt(parts[0]);
                        eval.setMateIn(mateIn);
                        // Convert mate to centipawns (very high value)
                        eval.setCentipawns(mateIn > 0 ? 10000 : -10000);
                    } catch (NumberFormatException e) {
                        logger.warn("Could not parse mate value from: {}", line);
                    }
                }

                // Parse depth
                if (line.contains("depth")) {
                    try {
                        int depthIndex = line.indexOf("depth") + 6;
                        String depthStr = line.substring(depthIndex).trim().split(" ")[0];
                        eval.setDepth(Integer.parseInt(depthStr));
                    } catch (Exception e) {
                        // Ignore parsing errors for depth
                    }
                }

                // Parse principal variation (best line)
                if (line.contains("pv")) {
                    int pvIndex = line.indexOf("pv") + 3;
                    String[] moves = line.substring(pvIndex).trim().split(" ");
                    if (moves.length > 0 && !moves[0].isEmpty()) {
                        eval.setBestMove(moves[0]);
                    }
                }
            }

            if (line.startsWith("bestmove")) {
                // Final best move
                String[] parts = line.split(" ");
                if (parts.length > 1) {
                    eval.setBestMove(parts[1]);
                }
                break;
            }
        }
        
        // Check if we timed out
        if ((System.currentTimeMillis() - startTime) >= timeoutMillis) {
            logger.warn("Engine analysis timed out after {} seconds", ANALYSIS_TIMEOUT_SECONDS);
        }

        return eval;
    }

    // Sends a command to the engine via UCI protocol
    private void sendCommand(String command) throws IOException {
        writer.write(command + "\n");
        writer.flush();
        logger.debug("Sent command: {}", command);
    }

    // Waits for a specific response from the engine with timeout
    private void waitForResponse(String expected, int timeoutSeconds) throws IOException {
        long startTime = System.currentTimeMillis();
        long timeoutMillis = timeoutSeconds * 1000L;
        String line;
        
        while ((System.currentTimeMillis() - startTime) < timeoutMillis) {
            // Check if data is available to read
            if (!reader.ready()) {
                try {
                    Thread.sleep(10); // Small delay to avoid busy waiting
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Wait interrupted");
                }
                continue;
            }
            
            line = reader.readLine();
            if (line == null) {
                break;
            }
            
            logger.debug("Received: {}", line);
            if (line.contains(expected)) {
                return;
            }
        }
        
        throw new IOException("Engine timeout: no response '" + expected + "' within " + timeoutSeconds + " seconds");
    }

    // Stops the chess engine process and closes all streams
    public void stopEngine() {
        try {
            if (writer != null) {
                sendCommand("quit");
                writer.close();
            }
            if (reader != null) {
                reader.close();
            }
            if (engineProcess != null) {
                engineProcess.waitFor(5, TimeUnit.SECONDS);
                if (engineProcess.isAlive()) {
                    engineProcess.destroyForcibly();
                }
            }
            logger.info("Engine stopped");
        } catch (Exception e) {
            logger.error("Error stopping engine", e);
        }
    }

    // Sets the analysis time per move in milliseconds
    public void setMoveTime(int moveTime) {
        this.moveTime = moveTime;
    }

    // Checks if engine is initialized and ready for analysis
    public boolean isReady() {
        return isReady;
    }

    // Container class for chess engine evaluation results
    public static class EngineEvaluation {
        // Evaluation in centipawns (positive = White advantage)
        private int centipawns;
        
        // Number of moves until mate (positive = White mates, negative = Black mates)
        private Integer mateIn;
        
        // Best move in UCI notation (e.g., "e2e4", "g1f3")
        private String bestMove;
        
        // Search depth reached by engine
        private int depth;

        public int getCentipawns() {
            return centipawns;
        }

        public void setCentipawns(int centipawns) {
            this.centipawns = centipawns;
        }

        public Integer getMateIn() {
            return mateIn;
        }

        public void setMateIn(Integer mateIn) {
            this.mateIn = mateIn;
        }

        public String getBestMove() {
            return bestMove;
        }

        public void setBestMove(String bestMove) {
            this.bestMove = bestMove;
        }

        public int getDepth() {
            return depth;
        }

        public void setDepth(int depth) {
            this.depth = depth;
        }

        public double getEvaluationInPawns() {
            return centipawns / 100.0;
        }

        @Override
        public String toString() {
            if (mateIn != null) {
                return "Mate in " + mateIn;
            }
            return String.format("%.2f", getEvaluationInPawns());
        }
    }
}