package com.chess.analyzer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.concurrent.TimeUnit;

public class EngineService {
    private static final Logger logger = LoggerFactory.getLogger(EngineService.class);
    private Process engineProcess;
    private BufferedReader reader;
    private BufferedWriter writer;
    private String enginePath;
    private int depth = 20;
    private int moveTime = 2000; // milliseconds
    private boolean isReady = false;

    public EngineService(String enginePath) {
        this.enginePath = enginePath;
    }

    public void startEngine() throws IOException {
        logger.info("Starting chess engine at: {}", enginePath);
        ProcessBuilder pb = new ProcessBuilder(enginePath);
        pb.redirectErrorStream(true);
        engineProcess = pb.start();

        reader = new BufferedReader(new InputStreamReader(engineProcess.getInputStream()));
        writer = new BufferedWriter(new OutputStreamWriter(engineProcess.getOutputStream()));

        // Initialize UCI
        sendCommand("uci");
        waitForResponse("uciok");

        // Set options
        sendCommand("setoption name Threads value 4");
        sendCommand("setoption name Hash value 256");

        sendCommand("isready");
        waitForResponse("readyok");

        isReady = true;
        logger.info("Engine initialized successfully");
    }

    public EngineEvaluation analyzePosition(String fen) throws IOException {
        if (!isReady) {
            throw new IllegalStateException("Engine not initialized");
        }

        sendCommand("position fen " + fen);
        sendCommand("go movetime " + moveTime);

        return parseEvaluation();
    }

    public EngineEvaluation analyzePositionWithTime(String fen, int milliseconds) throws IOException {
        if (!isReady) {
            throw new IllegalStateException("Engine not initialized");
        }

        sendCommand("position fen " + fen);
        sendCommand("go movetime " + milliseconds);

        return parseEvaluation();
    }

    public EngineEvaluation analyzePositionFast(String fen) throws IOException {
        if (!isReady) {
            throw new IllegalStateException("Engine not initialized");
        }

        sendCommand("position fen " + fen);
        sendCommand("go depth 15 movetime 500");  // Fast analysis

        return parseEvaluation();
    }

    private EngineEvaluation parseEvaluation() throws IOException {
        EngineEvaluation eval = new EngineEvaluation();
        String line;

        while ((line = reader.readLine()) != null) {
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

        return eval;
    }

    private void sendCommand(String command) throws IOException {
        writer.write(command + "\n");
        writer.flush();
        logger.debug("Sent command: {}", command);
    }

    private void waitForResponse(String expected) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            logger.debug("Received: {}", line);
            if (line.contains(expected)) {
                return;
            }
        }
    }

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

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public void setMoveTime(int moveTime) {
        this.moveTime = moveTime;
    }

    public boolean isReady() {
        return isReady;
    }

    // Inner class for evaluation results
    public static class EngineEvaluation {
        private int centipawns;
        private Integer mateIn;
        private String bestMove;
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