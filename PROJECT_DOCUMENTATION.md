# 🎓 Complete Chess Analyzer Project Guide

## 📖 Table of Contents
1. [Project Overview](#1-project-overview)
2. [File-by-File Breakdown](#2-file-by-file-breakdown)
3. [Data Flow Diagrams](#3-data-flow-diagrams)
4. [Key Algorithms](#4-key-algorithms)

---

## 1. Project Overview

### What This Application Does
This is a **professional chess game analysis tool** similar to Chess.com's analysis feature:

```
┌────────────────────────────────────────────────────────────────┐
│                    CHESS ANALYZER WORKFLOW                      │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  📝 INPUT                                                      │
│  └── PGN (Portable Game Notation) text                        │
│                                                                │
│  🔄 PROCESSING                                                 │
│  ├── Parse PGN → Extract moves                                │
│  ├── For each move:                                           │
│  │   ├── Send position to Stockfish                          │
│  │   ├── Get engine evaluation                               │
│  │   ├── Calculate centipawn loss                            │
│  │   └── Classify move quality                               │
│  └── Calculate accuracy using Chess.com formula              │
│                                                                │
│  📊 OUTPUT                                                     │
│  ├── Player accuracy percentages                              │
│  ├── Estimated ratings                                        │
│  ├── Move-by-move classifications                             │
│  └── Interactive board + evaluation chart                     │
└────────────────────────────────────────────────────────────────┘
```

### Technology Stack
| Technology | Purpose |
|------------|---------|
| **Java 25** | Main programming language |
| **JavaFX 25** | Desktop UI framework |
| **SQLite** | Local database storage |
| **HikariCP** | Database connection pooling |
| **Stockfish** | Chess engine (UCI protocol) |
| **chesslib 1.3.2** | PGN parsing & move validation |
| **SLF4J + Logback** | Logging |
| **Maven** | Build tool & dependencies |

### Architecture: MVC Pattern
```
┌─────────────────────────────────────────────────────────────────┐
│                        MVC ARCHITECTURE                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│   VIEW (FXML files)          Like the MENU & DINING ROOM        │
│   ├── main.fxml              - What customers see               │
│   ├── analysis.fxml          - The presentation layer           │
│   └── history.fxml                                              │
│              │                                                  │
│              ▼                                                  │
│   CONTROLLER (Java)          Like the WAITER                    │
│   ├── MainController         - Takes orders (user input)        │
│   ├── AnalysisController     - Delivers food (shows results)    │
│   └── HistoryController      - Coordinates everything           │
│              │                                                  │
│              ▼                                                  │
│   MODEL + SERVICES           Like the KITCHEN                   │
│   ├── Game, Move (models)    - The ingredients (data)           │
│   ├── AnalysisService        - The head chef (business logic)   │
│   ├── EngineService          - Sous chef (talks to Stockfish)   │
│   └── GameDAO                - The pantry (database access)     │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### Project Structure
```
src/main/java/com/chess/analyzer/
│
├── 📂 model/           ← DATA CLASSES (Plain Java objects)
│   ├── Game.java       → Represents a chess game
│   ├── Move.java       → Represents a single move
│   ├── PlayerColor.java → Enum: WHITE or BLACK
│   └── MoveClassification.java → Enum: BRILLIANT, GREAT, BEST, etc.
│
├── 📂 controller/      ← USER INTERFACE LOGIC
│   ├── MainController.java     → Handles the main window
│   ├── AnalysisController.java → Shows detailed analysis
│   └── HistoryController.java  → Shows past games
│
├── 📂 service/         ← BUSINESS LOGIC
│   ├── AnalysisService.java → Coordinates the whole analysis
│   ├── EngineService.java   → Communicates with Stockfish
│   ├── PGNParser.java       → Parses PGN notation
│   └── MoveClassifier.java  → Classifies moves
│
├── 📂 dao/             ← DATABASE ACCESS
│   ├── GameDAO.java         → Saves/loads games from SQLite
│   ├── DatabaseConnection.java → Manages database connections
│   └── SchemaManager.java   → Schema utilities
│
└── Main.java           ← THE ENTRY POINT (main method)
```

---

## 2. File-by-File Breakdown

### 📁 Entry Point

#### Main.java
**Purpose:** The application's entry point - starts everything

```
┌─────────────────────────────────────────────────────────────┐
│                    Main.java Structure                       │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  main(args)                    ← JVM entry point            │
│       │                                                     │
│       ▼                                                     │
│  launch(args)                  ← Starts JavaFX runtime      │
│       │                                                     │
│       ▼                                                     │
│  start(Stage)                  ← Creates main window        │
│       │                                                     │
│       ├── loadProperties()     → Load config files          │
│       ├── initializeDatabase() → Setup SQLite               │
│       ├── initializeEngine()   → Start Stockfish            │
│       └── loadMainUI()         → Show main.fxml             │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

**Key Functions:**

| Function | What It Does |
|----------|--------------|
| `start(Stage)` | JavaFX lifecycle method - called when app starts |
| `initializeDatabase()` | Creates SQLite database file, applies schema |
| `initializeEngine()` | Starts Stockfish.exe process |
| `loadMainUI(Stage)` | Loads main.fxml into the window |
| `loadProperties()` | Reads database.properties config file |
| `cleanup()` | Stops engine, closes database on app exit |
| `backupDatabase()` | Creates .backup file using SQLite VACUUM |

---

### 📁 Model Layer (Data Classes)

#### Game.java
**Purpose:** Represents a complete chess game with all metadata

```java
// This is a POJO (Plain Old Java Object) - just holds data
public class Game {
    // Identity
    private int gameId;              // Database primary key
    
    // Players
    private String whitePlayer;      // "Magnus Carlsen"
    private String blackPlayer;      // "Hikaru Nakamura"
    private Integer whiteRating;     // 2850 (if known)
    private Integer blackRating;     // 2795 (if known)
    
    // Game metadata
    private String result;           // "1-0", "0-1", "1/2-1/2"
    private String event;            // "World Championship"
    private String site;             // "Dubai"
    private LocalDate gameDate;      // 2024-12-24
    private String pgnText;          // Original PGN text
    
    // Analysis results (populated after analysis)
    private Double whiteAccuracy;    // 94.5%
    private Double blackAccuracy;    // 89.2%
    private Integer estimatedWhiteRating;  // ~2650
    private Integer estimatedBlackRating;  // ~2400
    
    // Moves list
    private List<Move> moves;        // All analyzed moves
}
```

**Why separate from Move?** A Game is the "parent" container. One game has many moves - this is a **one-to-many relationship**.

---

#### Move.java
**Purpose:** Represents ONE half-move with complete analysis

```java
public class Move {
    // Identity
    private int moveId;              // Database primary key
    private int gameId;              // Foreign key to Game
    private int moveNumber;          // 1, 2, 3... (which turn)
    private PlayerColor playerColor; // WHITE or BLACK
    
    // The actual move
    private String moveNotation;     // "Nf3", "e4", "O-O"
    
    // Board state (for displaying position)
    private String fenBefore;        // Position BEFORE move
    private String fenAfter;         // Position AFTER move
    
    // Engine analysis
    private Double evaluationBefore; // +0.5 (White slightly better)
    private Double evaluationAfter;  // +0.2 (evaluation changed)
    private String bestMove;         // "e2e4" (what engine recommended)
    private Integer centipawnLoss;   // 30 (lost 0.30 pawns worth)
    
    // Classification
    private MoveClassification classification; // BRILLIANT, BLUNDER, etc.
    
    // Move properties
    private boolean isCapture;       // Did piece take another?
    private boolean isCheck;         // Did it give check?
    private boolean isCastle;        // Was it O-O or O-O-O?
}
```

**FEN (Forsyth-Edwards Notation):** A string that encodes the entire board position:
```
rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1
└─────────── pieces ────────────┘ │ └┬─┘   │ │
                                  │  │     │ └── Move number
                                  │  │     └──── Halfmove clock
                                  │  └────────── Castling rights
                                  └────────────── Whose turn (w=white)
```

---

#### PlayerColor.java
**Purpose:** Simple enum for player sides

```java
public enum PlayerColor {
    WHITE, BLACK;
    
    @Override
    public String toString() {
        return name().toLowerCase();  // Returns "white" or "black"
    }
}
```

**Why use enum instead of String?** Type safety! The compiler prevents typos like "whitte".

---

#### MoveClassification.java
**Purpose:** Categorizes move quality with display info

```java
public enum MoveClassification {
    BRILLIANT("Brilliant", "#1BACA6"),    // Teal - exceptional move
    GREAT("Great", "#5C9FA8"),            // Blue-gray
    BEST("Best", "#96BC4B"),              // Green - engine's choice
    EXCELLENT("Excellent", "#96AF8B"),    // Light green
    GOOD("Good", "#A0A0A0"),              // Gray - solid move
    INACCURACY("Inaccuracy", "#F0C15C"),  // Yellow - small mistake
    MISTAKE("Mistake", "#E8A641"),        // Orange - bad move
    BLUNDER("Blunder", "#CA3431"),        // Red - game-losing
    BOOK("Book", "#A88865"),              // Brown - theory move
    FORCED("Forced", "#7FA2C8");          // Blue - only option
    
    private final String displayName;     // For UI display
    private final String color;           // Hex color for styling
}
```

---

### 📁 Service Layer (Business Logic)

#### EngineService.java
**Purpose:** Communicates with Stockfish chess engine using UCI protocol

```
┌─────────────────────────────────────────────────────────────────┐
│                    UCI Protocol Communication                    │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  YOUR APP                              STOCKFISH.EXE            │
│  ────────                              ──────────────           │
│      │                                      │                   │
│      │──── "uci" ──────────────────────────▶│                   │
│      │◀─── "id name Stockfish 17" ─────────│                   │
│      │◀─── "uciok" ────────────────────────│                   │
│      │                                      │                   │
│      │──── "isready" ──────────────────────▶│                   │
│      │◀─── "readyok" ──────────────────────│                   │
│      │                                      │                   │
│      │──── "position fen <FEN>" ───────────▶│                   │
│      │──── "go depth 15 movetime 500" ─────▶│                   │
│      │◀─── "info depth 15 score cp 25 pv e2e4"│                │
│      │◀─── "bestmove e2e4" ────────────────│                   │
│      │                                      │                   │
└─────────────────────────────────────────────────────────────────┘
```

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `startEngine()` | Starts Stockfish process, initializes UCI |
| `analyzePosition(fen)` | Analyzes a position with default time |
| `analyzePositionFast(fen)` | Quick analysis (depth 15, 500ms) |
| `parseEvaluation()` | Reads engine output, extracts centipawns |
| `sendCommand(cmd)` | Writes command to engine's stdin |
| `waitForResponse(expected)` | Reads until expected response (with timeout) |
| `stopEngine()` | Sends "quit", closes process |

**EngineEvaluation Inner Class:**
```java
public static class EngineEvaluation {
    private int centipawns;        // 25 = 0.25 pawn advantage
    private Integer mateIn;        // 5 = mate in 5 moves
    private String bestMove;       // "e2e4" in UCI format
    private int depth;             // How deep engine searched
    
    public double getEvaluationInPawns() {
        return centipawns / 100.0;  // Convert 25cp → 0.25
    }
}
```

---

#### AnalysisService.java
**Purpose:** Orchestrates the entire game analysis process

```
┌────────────────────────────────────────────────────────────────┐
│                    analyzeGame() Flow                           │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  Input: Game with PGN text                                     │
│                                                                │
│  1. Extract moves from PGN                                     │
│     └── pgnParser.getMoveList(pgn) → ["e4", "e5", "Nf3", ...]  │
│                                                                │
│  2. For each move:                                             │
│     a) Get position FEN                                        │
│     b) engineService.analyzePosition(fen)                      │
│        └── Returns: bestMove, evaluation                       │
│     c) Apply move to board                                     │
│     d) Analyze position AFTER move                             │
│     e) Calculate centipawn loss                                │
│        └── loss = (evalAfterBest - evalAfterPlayed) × 100     │
│     f) Classify move (brilliant/blunder/etc)                   │
│     g) Create Move object with all data                        │
│                                                                │
│  3. Calculate accuracies                                       │
│     └── Chess.com formula: 103.1668 × e^(-0.04354 × cpLoss)   │
│                                                                │
│  4. Estimate ratings                                           │
│     └── Based on average loss + move classifications           │
│                                                                │
│  Output: Game with moves[], whiteAccuracy, blackAccuracy       │
└────────────────────────────────────────────────────────────────┘
```

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `analyzeGame(game, progressCallback)` | Main entry - analyzes entire game |
| `calculateAccuracy(moves, color)` | Chess.com accuracy formula |
| `estimateRating(moves, color)` | Estimate rating from move quality |
| `findMatchingMove(board, san)` | Convert SAN ("Nf3") to Move object |

**Centipawn Loss Calculation:**
```java
// Loss = how much worse your move was vs best move
// Example: Best move gives +1.00, you played +0.50
// Loss = (1.00 - 0.50) × 100 = 50 centipawns

double evalAfterBestMove = ...;   // Evaluate position after best move
double evalAfterPlayedMove = ...; // Evaluate position after your move
int centipawnLoss = (int)((evalAfterBestMove - evalAfterPlayedMove) * 100);
```

**Chess.com Accuracy Formula:**
```java
// Per-move accuracy based on centipawn loss
double moveAccuracy = 103.1668 * Math.exp(-0.04354 * cpLoss) - 3.1669;

// Examples:
// 0 cp loss   → 100% accuracy (perfect)
// 10 cp loss  → ~65% accuracy
// 50 cp loss  → ~10% accuracy
// 100 cp loss → ~1% accuracy
// 500+ cp     → 0% accuracy
```

---

#### PGNParser.java
**Purpose:** Parses PGN text into structured data

```
┌────────────────────────────────────────────────────────────────┐
│                         PGN Format                              │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  [Event "Casual Game"]         ← Metadata tags                 │
│  [Site "Chess.com"]                                            │
│  [Date "2024.12.24"]                                           │
│  [White "Magnus Carlsen"]                                      │
│  [Black "Hikaru Nakamura"]                                     │
│  [Result "1-0"]                                                │
│  [WhiteElo "2850"]                                             │
│  [BlackElo "2795"]                                             │
│                                                                │
│  1. e4 e5 2. Nf3 Nc6 3. Bb5    ← Move text (SAN notation)     │
│  a6 4. Ba4 Nf6 5. O-O 1-0                                      │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `parsePGN(pgnText)` | Extract Game object with all metadata |
| `getMoveList(pgnText)` | Extract just the moves as List<String> |
| `validatePGN(pgnText)` | Check if PGN is valid |
| `extractMetadata(pgnText)` | Parse [Tag "Value"] pairs |
| `parseDate(dateStr)` | Handle multiple date formats |

**Why temporary files?** The chesslib library requires file input:
```java
File temp = File.createTempFile("pgn_", ".pgn");
try (FileWriter writer = new FileWriter(temp)) {
    writer.write(pgnText);
}
PgnHolder holder = new PgnHolder(temp.getAbsolutePath());
holder.loadPgn();
// ... use the data ...
temp.delete();  // Clean up
```

---

#### MoveClassifier.java
**Purpose:** Determines move quality based on centipawn loss

```java
// Thresholds (in centipawns)
BLUNDER_THRESHOLD    = 200;  // > 2.00 pawn loss
MISTAKE_THRESHOLD    = 100;  // > 1.00 pawn loss
INACCURACY_THRESHOLD = 50;   // > 0.50 pawn loss
GOOD_THRESHOLD       = 20;   // > 0.20 pawn loss
EXCELLENT_THRESHOLD  = 10;   // > 0.10 pawn loss
```

**Classification Logic:**
```
┌────────────────────────────────────────────────────────────────┐
│                    Move Classification                          │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  Centipawn Loss:                                               │
│                                                                │
│   0 cp      → BEST      (exactly engine's choice)              │
│   1-10 cp   → EXCELLENT (tiny inaccuracy)                      │
│   11-20 cp  → GOOD      (small inaccuracy)                     │
│   21-50 cp  → INACCURACY (noticeable but not bad)              │
│   51-100 cp → MISTAKE   (significant error)                    │
│   100+ cp   → BLUNDER   (game-changing mistake)                │
│                                                                │
│  Special cases:                                                │
│   • BOOK    - Opening theory move (~0 eval difference)         │
│   • BRILLIANT - Sacrifice that wins (some cp loss but winning) │
│   • GREAT   - Good move in complex position                    │
│   • FORCED  - Only reasonable move available                   │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

---

### 📁 DAO Layer (Database Access)

#### DatabaseConnection.java
**Purpose:** Singleton managing SQLite connections with HikariCP pool

```
┌────────────────────────────────────────────────────────────────┐
│                  Connection Pool Architecture                   │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  Application                    HikariCP Pool                  │
│  ───────────                    ─────────────                  │
│      │                               │                         │
│      │── getConnection() ───────────▶│                         │
│      │                               │── Get idle connection   │
│      │◀── Connection ───────────────│   or create new one     │
│      │                               │                         │
│      │── conn.close() ──────────────▶│                         │
│      │                               │── Return to pool        │
│      │                               │   (NOT actually closed) │
│                                                                │
│  Why pooling?                                                  │
│  • Creating connections is SLOW (authentication, network)      │
│  • Pool reuses connections → much faster                       │
│  • Limits max connections to prevent overload                  │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

**Singleton Pattern:**
```java
public static synchronized DatabaseConnection getInstance() {
    if (instance == null) {
        instance = new DatabaseConnection();  // Create only once
    }
    return instance;  // Always return same instance
}
```

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `getInstance()` | Get singleton instance |
| `getConnection()` | Borrow connection from pool |
| `createTables(conn)` | Execute schema SQL |
| `testConnection()` | Verify database is accessible |
| `close()` | Shutdown pool on app exit |

---

#### GameDAO.java
**Purpose:** All database operations for games and moves

**DAO Pattern (Data Access Object):**
```
┌────────────────────────────────────────────────────────────────┐
│                       DAO Pattern                               │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  Controller ─────▶ Service ─────▶ DAO ─────▶ Database          │
│                                                                │
│  Why separate DAO?                                             │
│  • Service contains BUSINESS logic (calculations)              │
│  • DAO contains DATABASE logic (SQL queries)                   │
│  • If you switch from SQLite to MySQL, only change DAO         │
│  • Easier to test - can mock the DAO                           │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `saveGame(game)` | INSERT game, returns generated ID |
| `saveMoves(moves)` | Batch INSERT all moves |
| `getGameById(id)` | SELECT single game |
| `getAllGames()` | SELECT all games (for history) |
| `searchGames(name)` | SELECT with LIKE pattern |
| `getMovesForGame(id)` | SELECT moves for a game |
| `deleteGame(id)` | DELETE game (cascades to moves) |
| `updatePlayerStatistics()` | UPSERT player stats |

**Batch Insert Example (Performance):**
```java
public void saveMoves(List<Move> moves) {
    String sql = "INSERT INTO moves (...) VALUES (?, ?, ?, ...)";
    
    conn.setAutoCommit(false);  // Start transaction
    
    for (Move move : moves) {
        stmt.setInt(1, move.getGameId());
        stmt.setString(2, move.getMoveNotation());
        // ... set all parameters ...
        stmt.addBatch();  // Add to batch (don't execute yet)
    }
    
    stmt.executeBatch();  // Execute ALL at once
    conn.commit();        // Commit transaction
}
// This is MUCH faster than 100 separate INSERTs
```

---

#### SchemaManager.java
**Purpose:** Database schema utilities (export, info)

| Function | Purpose |
|----------|---------|
| `exportSchemaToFile(path)` | Dump schema to .sql file |
| `printDatabaseInfo()` | Log table counts and stats |

---

### 📁 Controller Layer (UI Logic)

#### MainController.java
**Purpose:** Main window - PGN input and analysis triggering

**FXML Binding:**
```xml
<!-- In main.fxml -->
<TextArea fx:id="pgnTextArea" .../>
<Button onAction="#handleAnalyze" .../>
<ProgressBar fx:id="analysisProgress" .../>
```

```java
// In MainController.java
@FXML private TextArea pgnTextArea;        // Linked to fx:id
@FXML private ProgressBar analysisProgress;

@FXML
private void handleAnalyze() {             // Linked to onAction
    // This runs when button clicked
}
```

**Background Task (Threading):**
```java
Task<Game> analysisTask = new Task<>() {
    @Override
    protected Game call() throws Exception {
        // RUNS IN BACKGROUND THREAD
        // Safe to do slow operations here
        
        updateProgress(50, 100);   // Update progress bar
        updateMessage("Analyzing...");
        
        return analyzedGame;
    }
    
    @Override
    protected void succeeded() {
        // RUNS ON UI THREAD
        // Safe to update UI here
        showResults(getValue());
    }
};

new Thread(analysisTask).start();
```

**Why use Task?**
```
┌────────────────────────────────────────────────────────────────┐
│                     Threading in JavaFX                         │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  WRONG (UI freezes):                                           │
│  ────────────────────                                          │
│  handleAnalyze() {                                             │
│      analyzeGame();  // Takes 30 seconds                       │
│      // UI frozen! User can't click anything!                  │
│  }                                                             │
│                                                                │
│  RIGHT (UI responsive):                                        │
│  ─────────────────────                                         │
│  handleAnalyze() {                                             │
│      Task<Game> task = new Task<>() {                          │
│          @Override                                             │
│          protected Game call() {                               │
│              return analyzeGame();  // Background thread       │
│          }                                                     │
│      };                                                        │
│      new Thread(task).start();                                │
│      // UI stays responsive! Progress bar updates!             │
│  }                                                             │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

---

#### AnalysisController.java
**Purpose:** Displays detailed game analysis with board and charts

**Key Components:**
| Component | Purpose |
|-----------|---------|
| `movesTable` | TableView showing all moves with classifications |
| `evaluationChart` | LineChart showing position evaluation over time |
| `chessBoard` | GridPane displaying piece positions |
| `moveDetailsArea` | TextArea with detailed move info |

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `setGame(game)` | Initialize view with game data |
| `displayBoardFromFen(fen)` | Draw board from FEN string |
| `populateEvaluationChart()` | Create eval graph |
| `handleNextMove()` / `handlePreviousMove()` | Navigate moves |
| `updateMoveDisplay()` | Update all UI when move selected |

**FEN to Board Display:**
```java
private void displayBoardFromFen(String fen) {
    // FEN: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1"
    //       ^^^^^^^^ first part = piece positions
    
    String[] ranks = fen.split(" ")[0].split("/");
    // ranks[0] = "rnbqkbnr" (row 8, Black's back rank)
    // ranks[7] = "RNBQKBNR" (row 1, White's back rank)
    
    for (int row = 0; row < 8; row++) {
        for (char c : ranks[row].toCharArray()) {
            if (Character.isDigit(c)) {
                // "4" means 4 empty squares
                addEmptySquares(Character.getNumericValue(c));
            } else {
                // 'K' = White King, 'k' = Black King, etc.
                addPiece(row, col, c);
            }
        }
    }
}
```

**Piece Unicode Characters:**
```java
// White pieces (uppercase in FEN)
'K' → "♔"  // King
'Q' → "♕"  // Queen
'R' → "♖"  // Rook
'B' → "♗"  // Bishop
'N' → "♘"  // Knight
'P' → "♙"  // Pawn

// Black pieces (lowercase in FEN)
'k' → "♚"
'q' → "♛"
'r' → "♜"
'b' → "♝"
'n' → "♞"
'p' → "♟"
```

---

#### HistoryController.java
**Purpose:** Shows list of all analyzed games

**Key Functions:**

| Function | Purpose |
|----------|---------|
| `loadGames()` | Fetch all games from database |
| `handleSearch()` | Filter games by player name |
| `handleView()` | Open analysis view for selected game |
| `handleDelete()` | Delete game (with confirmation) |
| `handleRefresh()` | Reload game list |

---

### 📁 Resources

#### main.fxml
**Purpose:** Main window layout in XML

**Key Structure:**
```xml
<BorderPane>
    <top>
        <MenuBar>...</MenuBar>      <!-- File, Help menus -->
    </top>
    
    <center>
        <VBox>
            <Label text="Chess Game Analyzer"/>  <!-- Title -->
            <TextArea fx:id="pgnTextArea"/>      <!-- PGN input -->
            <Button onAction="#handleAnalyze"/>  <!-- Analyze button -->
            <ProgressBar fx:id="analysisProgress"/> <!-- Progress -->
            <Label fx:id="statusLabel"/>         <!-- Status text -->
        </VBox>
    </center>
    
    <bottom>
        <HBox>...</HBox>            <!-- Footer -->
    </bottom>
</BorderPane>
```

#### database.properties
**Purpose:** Database configuration

```properties
db.driver=org.sqlite.JDBC
db.url=jdbc:sqlite:chess_analyzer.db

# HikariCP pool settings
hikari.connectionTimeout=30000
hikari.maximumPoolSize=5
```

#### pom.xml
**Purpose:** Maven build configuration

**Key Dependencies:**
- `javafx-controls`, `javafx-fxml` - UI Framework
- `sqlite-jdbc` - Database driver
- `HikariCP` - Connection pooling
- `chesslib` - Chess logic & PGN parsing
- `slf4j-api`, `logback-classic` - Logging

---

## 3. Data Flow Diagrams

### Complete Analysis Flow

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         COMPLETE DATA FLOW                                │
├──────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  User pastes PGN                                                         │
│       │                                                                  │
│       ▼                                                                  │
│  ┌─────────────────┐                                                     │
│  │ MainController  │ handleAnalyze()                                     │
│  │ (UI Thread)     │                                                     │
│  └────────┬────────┘                                                     │
│           │ Creates Task<Game>                                           │
│           ▼                                                              │
│  ┌─────────────────┐     ┌─────────────────┐                            │
│  │ Background      │────▶│ PGNParser       │ parsePGN()                 │
│  │ Thread          │     │                 │ getMoveList()              │
│  │                 │     └────────┬────────┘                            │
│  │                 │              │ Returns Game + List<String> moves   │
│  │                 │              ▼                                      │
│  │                 │     ┌─────────────────┐                            │
│  │                 │────▶│ GameDAO         │ saveGame()                 │
│  │                 │     │                 │ → Returns gameId           │
│  │                 │     └────────┬────────┘                            │
│  │                 │              │                                      │
│  │                 │              ▼                                      │
│  │                 │     ┌─────────────────┐                            │
│  │                 │────▶│ AnalysisService │ analyzeGame()              │
│  │                 │     │                 │                            │
│  │                 │     │  For each move: │                            │
│  │                 │     │  ┌────────────┐ │     ┌─────────────────┐   │
│  │                 │     │  │EngineServ.│─┼────▶│ Stockfish.exe   │   │
│  │                 │     │  │analyze()  │ │     │ (UCI Protocol)  │   │
│  │                 │     │  └────────────┘ │     └─────────────────┘   │
│  │                 │     │        │        │                            │
│  │                 │     │        ▼        │                            │
│  │                 │     │  ┌────────────┐ │                            │
│  │                 │     │  │MoveClassif.│ │ classifyMove()            │
│  │                 │     │  └────────────┘ │                            │
│  │                 │     │        │        │                            │
│  │                 │     │        ▼        │                            │
│  │                 │     │  Calculate      │ accuracy & ratings         │
│  │                 │     └────────┬────────┘                            │
│  │                 │              │ Returns analyzed Game               │
│  │                 │              ▼                                      │
│  │                 │     ┌─────────────────┐                            │
│  │                 │────▶│ GameDAO         │ saveMoves()               │
│  │                 │     │                 │ updatePlayerStatistics()   │
│  └────────┬────────┘     └─────────────────┘                            │
│           │ Task completes                                              │
│           ▼                                                              │
│  ┌─────────────────┐                                                     │
│  │ MainController  │ succeeded() callback                               │
│  │ (UI Thread)     │                                                     │
│  │                 │ openAnalysisView(game)                             │
│  └────────┬────────┘                                                     │
│           │                                                              │
│           ▼                                                              │
│  ┌─────────────────┐                                                     │
│  │AnalysisControl. │ setGame(game)                                      │
│  │                 │ displayBoardFromFen()                              │
│  │                 │ populateEvaluationChart()                          │
│  └─────────────────┘                                                     │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Key Algorithms

### Chess.com Accuracy Formula

```
Accuracy per move = 103.1668 × e^(-0.04354 × centipawnLoss) - 3.1669

Overall Accuracy = Average of all move accuracies
```

**Examples:**
| Centipawn Loss | Move Accuracy |
|----------------|---------------|
| 0 cp | 100% |
| 10 cp | ~65% |
| 25 cp | ~35% |
| 50 cp | ~10% |
| 100 cp | ~1% |
| 500+ cp | 0% |

### Rating Estimation Algorithm

```
Base Rating = 2000

Adjustments:
- Subtract: avgCpLoss × 3.5
- Subtract: (blunders/moves) × 600
- Subtract: (mistakes/moves) × 350
- Subtract: (inaccuracies/moves) × 180
- Add: excellentMoves × 15
- Add: brilliantMoves × 40

Clamp to range: 400 - 3200
Round to nearest 50
```

### Move Classification Thresholds

| Classification | Centipawn Loss Range |
|----------------|---------------------|
| BEST | 0 cp |
| EXCELLENT | 1-10 cp |
| GOOD | 11-20 cp |
| INACCURACY | 21-50 cp |
| MISTAKE | 51-100 cp |
| BLUNDER | 100+ cp |

---

## 5. Quick Reference

### Layer Summary

| Layer | Classes | Responsibility |
|-------|---------|----------------|
| **Entry** | Main | App lifecycle, initialization |
| **Model** | Game, Move, Enums | Data structures |
| **Service** | AnalysisService, EngineService, PGNParser, MoveClassifier | Business logic |
| **DAO** | GameDAO, DatabaseConnection, SchemaManager | Database operations |
| **Controller** | MainController, AnalysisController, HistoryController | UI logic |
| **View** | FXML files, CSS | Layout and styling |

### Key Design Patterns Used

| Pattern | Where Used | Purpose |
|---------|------------|---------|
| **MVC** | Entire app | Separate concerns |
| **Singleton** | DatabaseConnection | One instance for all |
| **DAO** | GameDAO | Isolate database logic |
| **Observer** | FXML binding | UI updates |
| **Factory** | FXMLLoader | Create controllers |

### Running the Application

```bash
# Using Maven wrapper
./mvnw javafx:run

# Or on Windows
mvnw.cmd javafx:run
```

---

*Generated on December 24, 2025*
