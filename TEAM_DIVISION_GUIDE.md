# 🎓 Chess Analyzer - Team Division Guide
## Project Presentation - 4 Team Members

---

## 📊 **PART 1: APPLICATION STARTUP & UI LAYER**
### 👤 **Team Member 1: Frontend & Application Entry**

#### 🎯 Your Responsibility
You handle **how the application starts** and **what users see first** (the main window and UI framework).

#### 📁 Files to Study
1. **Main.java** - Application entry point
2. **MainController.java** - Main window logic
3. **main.fxml** - Main window design
4. **pom.xml** - Project dependencies (focus on JavaFX)
5. **styles.css** - Visual styling

#### 🔑 Key Concepts to Understand

**1. How the App Starts:**
```
User double-clicks app
      ↓
Main.java starts
      ↓
Loads main.fxml (window design)
      ↓
Creates MainController
      ↓
Shows window to user
```

**2. Main.java Responsibilities:**
- Initializes JavaFX application
- Loads the main.fxml file
- Sets up the primary stage (window)
- Handles application-wide settings

**3. MainController.java Responsibilities:**
- Handles "Analyze" button clicks
- Takes PGN text input from user
- Validates the input
- Opens the analysis window
- Opens the history window
- Switches between different screens

**4. FXML Files:**
- `main.fxml`: The main input screen where users paste PGN text
- Layout includes: TextArea for PGN, Analyze button, View History button

#### 📝 What to Explain in Presentation
1. **JavaFX Basics**: What is JavaFX and why we use it
2. **MVC Pattern - View Layer**: How FXML files define the UI
3. **Application Lifecycle**: From startup to displaying the window
4. **Event Handling**: How button clicks are connected to controller methods
5. **Scene Management**: How we switch between different screens

#### 💡 Demo Points
- Show how Main.java launches the app
- Show the main.fxml file structure
- Explain the @FXML annotations in MainController
- Demonstrate clicking "Analyze" button flow

---

## 📊 **PART 2: CHESS ENGINE INTEGRATION**
### 👤 **Team Member 2: Stockfish Engine Communication**

#### 🎯 Your Responsibility
You handle **how we communicate with the chess engine** (Stockfish) to get move evaluations.

#### 📁 Files to Study
1. **EngineService.java** - Main engine communication
2. **stockfish/** folder - The chess engine itself
3. **AnalysisService.java** - Uses EngineService (focus on engine parts only)
4. Stockfish **README.md** - Understanding what Stockfish is

#### 🔑 Key Concepts to Understand

**1. What is Stockfish?**
- World's strongest open-source chess engine
- Evaluates chess positions
- Suggests best moves
- Communicates via UCI (Universal Chess Interface) protocol

**2. UCI Protocol Basics:**
```
Application → "uci" → Stockfish
Stockfish → "uciok" → Application

Application → "position startpos moves e2e4 e7e5" → Stockfish
Application → "go depth 20" → Stockfish
Stockfish → "bestmove e2e4 ponder e7e5" → Application
Stockfish → "info score cp 25" → Application (evaluation)
```

**3. EngineService.java Flow:**
```
startEngine()
    ↓
Initialize Stockfish process
    ↓
Send UCI commands
    ↓
evaluatePosition(moves)
    ↓
Parse evaluation (centipawns)
    ↓
Return score to AnalysisService
```

**4. Key Methods in EngineService:**
- `startEngine()`: Launches Stockfish process
- `evaluatePosition(String moves)`: Gets evaluation for a position
- `parseEvaluation(String response)`: Extracts centipawn score
- `getBestMove()`: Gets engine's suggested best move
- `stopEngine()`: Properly shuts down Stockfish

#### 📝 What to Explain in Presentation
1. **Chess Engines**: What they are and why we need them
2. **UCI Protocol**: How applications talk to chess engines
3. **Process Management**: Starting/stopping external processes in Java
4. **Evaluation Scores**: What centipawns mean (100 cp = 1 pawn advantage)
5. **Async Communication**: Reading engine output in real-time

#### 💡 Demo Points
- Show Stockfish folder and executable
- Explain a sample UCI command exchange
- Show how evaluatePosition() sends moves to engine
- Demonstrate centipawn evaluation (e.g., +250 means White is winning)

---

## 📊 **PART 3: GAME PARSING & MOVE ANALYSIS**
### 👤 **Team Member 3: PGN Parsing & Move Classification**

#### 🎯 Your Responsibility
You handle **converting chess notation to usable data** and **classifying move quality**.

#### 📁 Files to Study
1. **PGNParser.java** - Parses PGN format
2. **MoveClassifier.java** - Classifies move quality
3. **Move.java** - Move data structure
4. **Game.java** - Game data structure
5. **MoveClassification.java** - Classification enum
6. **PlayerColor.java** - Color enum

#### 🔑 Key Concepts to Understand

**1. What is PGN?**
```
Example PGN:
[Event "Casual Game"]
[White "Magnus Carlsen"]
[Black "Hikaru Nakamura"]

1. e4 e5 2. Nf3 Nc6 3. Bb5 a6
```
- Portable Game Notation - standard chess format
- Contains game metadata (players, date, etc.)
- Contains moves in algebraic notation

**2. PGNParser.java Flow:**
```
parseGame(pgnText)
    ↓
Extract metadata (player names, date, etc.)
    ↓
Extract move list (1. e4 e5 2. Nf3...)
    ↓
Convert to Move objects
    ↓
Return Game object
```

**3. Move Classification Logic:**
```
For each move:
    ↓
Get evaluation BEFORE move (e.g., +50)
Get evaluation AFTER move (e.g., +25)
    ↓
Calculate centipawn loss = 50 - 25 = 25 lost
    ↓
Classify based on loss:
- Loss 0-25: BEST/EXCELLENT
- Loss 25-50: GOOD
- Loss 50-100: INACCURACY
- Loss 100-200: MISTAKE
- Loss 200+: BLUNDER
```

**4. Move Classification Types:**
- **BRILLIANT**: Sacrificial best move (hard to find)
- **GREAT**: Very strong move
- **BEST**: Computer's top choice
- **EXCELLENT**: Near-perfect move (small loss)
- **GOOD**: Solid move
- **INACCURACY**: Slightly weak
- **MISTAKE**: Clear error
- **BLUNDER**: Major mistake
- **MISSED_WIN**: Failed to win

#### 📝 What to Explain in Presentation
1. **PGN Format**: Standard chess notation
2. **chesslib Library**: How we use it to parse PGN
3. **Move Representation**: How moves are stored in our system
4. **Centipawn Loss**: Measurement of move quality
5. **Classification Algorithm**: How we categorize moves
6. **Data Models**: Game and Move objects structure

#### 💡 Demo Points
- Show a sample PGN and explain its structure
- Demonstrate parsing: PGN text → Game object
- Show classification examples (e.g., -200 cp = BLUNDER)
- Explain accuracy calculation formula

---

## 📊 **PART 4: DATABASE & HISTORY MANAGEMENT**
### 👤 **Team Member 4: Data Persistence & Analysis Results**

#### 🎯 Your Responsibility
You handle **saving analyzed games to database** and **showing past game history**.

#### 📁 Files to Study
1. **DatabaseConnection.java** - Database setup
2. **GameDAO.java** - Database operations (Data Access Object)
3. **SchemaManager.java** - Database schema creation
4. **HistoryController.java** - History screen logic
5. **AnalysisController.java** - Analysis results display
6. **database_schema.sql** - Database structure
7. **history.fxml** - History screen design
8. **analysis.fxml** - Analysis screen design
9. **database.properties** - Database configuration

#### 🔑 Key Concepts to Understand

**1. Database Architecture:**
```
SQLite Database (chess_analyzer.db)
    │
    ├── games table
    │   ├── id (primary key)
    │   ├── white_player
    │   ├── black_player
    │   ├── event
    │   ├── date
    │   ├── white_accuracy
    │   ├── black_accuracy
    │   └── analyzed_at
    │
    └── moves table
        ├── id (primary key)
        ├── game_id (foreign key → games.id)
        ├── move_number
        ├── white_move
        ├── black_move
        ├── white_evaluation
        ├── black_evaluation
        ├── white_classification
        └── black_classification
```

**2. DAO Pattern Flow:**
```
Controller needs to save game
    ↓
Calls GameDAO.saveGame(game)
    ↓
GameDAO opens database connection
    ↓
Inserts into games table
Gets generated game_id
    ↓
Inserts all moves into moves table
    ↓
Commits transaction
    ↓
Closes connection
```

**3. Key Classes:**

**DatabaseConnection.java:**
- Sets up HikariCP connection pool
- Manages database connections efficiently
- Provides getConnection() method

**GameDAO.java:**
- `saveGame(Game game)`: Saves game + all moves
- `getAllGames()`: Retrieves all analyzed games
- `getGameById(int id)`: Gets specific game with moves
- `deleteGame(int id)`: Removes a game

**SchemaManager.java:**
- Creates tables if they don't exist
- Runs database_schema.sql
- Handles database initialization

**HistoryController.java:**
- Loads all games from database
- Displays in TableView
- Allows viewing/deleting games
- Opens analysis view for selected game

**AnalysisController.java:**
- Displays analysis results
- Shows move-by-move evaluations
- Displays accuracy percentages
- Shows classification chart

#### 📝 What to Explain in Presentation
1. **Database Choice**: Why SQLite (local, no server needed)
2. **DAO Pattern**: Separation of database logic from business logic
3. **Connection Pooling**: HikariCP for efficient connections
4. **Transaction Management**: Ensuring data consistency
5. **CRUD Operations**: Create, Read, Update, Delete
6. **UI Integration**: How database data populates TableViews

#### 💡 Demo Points
- Show the database schema diagram
- Explain the games-moves relationship (one-to-many)
- Demonstrate saving a game to database
- Show the history screen loading games
- Explain connection pooling benefits

---

## 🔄 **HOW ALL PARTS WORK TOGETHER**

### Complete Analysis Flow:
```
┌─────────────────────────────────────────────────────────────────┐
│                    COMPLETE WORKFLOW                            │
└─────────────────────────────────────────────────────────────────┘

PART 1 (Frontend)
    User pastes PGN → MainController receives input
              ↓
PART 3 (Parsing)
    PGNParser converts PGN → Game object with Move list
              ↓
PART 2 (Engine)
    For each move:
    EngineService sends position to Stockfish
    Gets evaluation score back
              ↓
PART 3 (Classification)
    MoveClassifier analyzes centipawn loss
    Assigns classification (BEST, GOOD, BLUNDER, etc.)
    Calculates player accuracy
              ↓
PART 4 (Database)
    GameDAO saves analyzed game to SQLite
    AnalysisController displays results to user
              ↓
PART 4 (History)
    HistoryController shows all past analyses
    User can view/delete old games
```

---

## 📋 **PRESENTATION TIPS FOR EACH MEMBER**

### General Structure (5-7 minutes per person):
1. **Introduction** (30 sec): "I'm responsible for [X] part"
2. **Overview** (1 min): High-level explanation of your part
3. **Code Walkthrough** (3 min): Show 2-3 key classes/methods
4. **Live Demo** (1-2 min): Demonstrate your part working
5. **Challenges** (30 sec): What was complex to understand
6. **Questions** (1 min): Take professor's questions

### Tips:
- **Use Diagrams**: Draw flows on whiteboard/slides
- **Show Code**: Open actual files in IDE during presentation
- **Relate to Real World**: Use analogies (restaurant, factory, etc.)
- **Test First**: Make sure you can run and demo your part
- **Know Dependencies**: Understand what other parts you depend on

---

## 🎯 **STUDY CHECKLIST**

### For Each Team Member:

#### Week 1: Understanding
- [ ] Read your assigned files completely
- [ ] Understand what each class does
- [ ] Draw your own diagrams of the flow
- [ ] Write down questions for teammates

#### Week 2: Deep Dive
- [ ] Trace through the code with debugger
- [ ] Understand how your part connects to others
- [ ] Prepare simple examples
- [ ] Test your part of the application

#### Week 3: Presentation Prep
- [ ] Create slides/diagrams for your part
- [ ] Practice explaining to non-technical person
- [ ] Prepare demo scenarios
- [ ] Review integration points with other parts

---

## 🤝 **TEAM COORDINATION**

### Meeting Schedule:
1. **Day 1**: Everyone reads their part independently
2. **Day 3**: Meet to explain flows to each other
3. **Day 5**: Practice complete walkthrough together
4. **Day 7**: Final rehearsal with timing

### What Each Member Should Explain to Others:
- **Member 1**: "Here's how I pass data to you..."
- **Member 2**: "Here's what I receive and what I return..."
- **Member 3**: "Here's how I transform that data..."
- **Member 4**: "Here's where I store the final results..."

---

## 📚 **ADDITIONAL RESOURCES**

### For Everyone:
- Read **PROJECT_DOCUMENTATION.md** for complete details
- Understand MVC pattern basics
- Review Java basics (classes, objects, methods)

### Part 1 (Frontend):
- JavaFX tutorial: https://openjfx.io/
- FXML documentation

### Part 2 (Engine):
- UCI protocol: https://www.chessprogramming.org/UCI
- Process management in Java

### Part 3 (Parsing):
- PGN format: https://en.wikipedia.org/wiki/Portable_Game_Notation
- chesslib documentation

### Part 4 (Database):
- SQLite basics
- JDBC tutorial
- DAO pattern explanation

---

## ❓ **COMMON PROFESSOR QUESTIONS**

### For Part 1:
- Why JavaFX over Swing?
- What is FXML and why separate from Java?
- How do you handle user input validation?

### For Part 2:
- Why external engine vs building our own?
- What happens if Stockfish crashes?
- How do you manage process communication?

### For Part 3:
- How do you handle invalid PGN?
- What's the accuracy calculation formula?
- How do you differentiate BRILLIANT from BEST?

### For Part 4:
- Why SQLite over MySQL?
- What is connection pooling?
- How do you handle database errors?

---

## ✅ **SUCCESS CRITERIA**

You're ready to present when:
- [ ] You can explain your part WITHOUT looking at code
- [ ] You can draw the flow diagram from memory
- [ ] You can answer "why we did it this way"
- [ ] You understand how you receive data and where you send it
- [ ] You can run and demo your specific part
- [ ] You know which classes/files are YOUR responsibility

---

## 🎓 **FINAL NOTES**

**Remember:**
1. **Each part is equally important** - the app won't work without any one part
2. **Focus on understanding YOUR part deeply** - don't try to learn everything
3. **Know the interfaces** - understand what data comes in and goes out
4. **Practice together** - the complete flow should be seamless
5. **Be honest** - If asked about another part, direct to the team member responsible

**Good luck with your presentation! 🚀**

---

## 📞 **Quick Reference: Who Does What**

| Member | Main Classes | Key Responsibility | Demo |
|--------|--------------|-------------------|------|
| **Member 1** | Main, MainController | App startup & main UI | Click "Analyze" button |
| **Member 2** | EngineService | Talk to Stockfish | Show engine evaluation |
| **Member 3** | PGNParser, MoveClassifier | Parse PGN & classify moves | Show move classification |
| **Member 4** | GameDAO, HistoryController | Save & retrieve games | Show history screen |
