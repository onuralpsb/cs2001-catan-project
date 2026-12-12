# Hearthland: a card-building game for 3–4 players

**CS2001 Object-Oriented Programming: Group Project, Topic 50 ("Catan")**

| Student | ID |
|---|---|
| Onur Alp Sabuncu | 230201045 |
| Çağrı Oyar | 230201017 |

Hearthland is a Java Swing desktop game. It implements the rules of the 2026 *CATAN card game*
by Benjamin Teuber (Kosmos; English edition *CATAN – On the Road*): produce resource cards, trade
once per turn, build roads, settlements, cities, metropolises and knights from a shared market,
react to events, compete for Longest Road and Largest Army, and be the first to reach 7 victory
points on your own turn. Players can be humans sharing one screen (hot-seat, with a private
handover screen) or computer players.

> **About the name and visuals.** The game mechanics follow the official rulebook (see
> `Rules` tab → "Interpretations and limits"). The application uses its own name, *Hearthland*,
> and its own card design, drawn entirely in Java 2D. It contains no artwork, logos or trade
> dress of the commercial game.

---

## 1. Requirements

| Item | Version used / required |
|---|---|
| JDK | **Java 21** (tested with OpenJDK 21, Homebrew `openjdk@21`). Any JDK ≥ 21 works. |
| Build tool | **Apache Maven 3.9+** (tested with 3.10). Optional: a plain `javac` build is described below. |
| Runtime dependencies | **None.** Only the Java SE standard library (Swing, Java 2D, NIO). |
| Test dependencies | JUnit Jupiter **5.11.4** (downloaded by Maven, test scope only) |
| OS | Any desktop OS with a display (tested on macOS 15/Apple Silicon). |

## 2. Build, run and test

All commands are run from the project folder (the one containing `pom.xml`).

```bash
mvn package
```
This compiles the code, runs all tests and creates **`target/hearthland.jar`**, a runnable JAR
with no external dependencies.

```bash
java -jar target/hearthland.jar
```

To run the test suite:

```bash
mvn test
```
The suite has 74 tests. The 15 GUI workflow tests open real Swing windows, so they need a
display. On a machine without one (e.g. CI), run
`mvn test -Dheadless=true`. The GUI workflow tests are then skipped and the other 59 run.

To build the JAR quickly without running the tests:

```bash
mvn -DskipTests package
```

### Without Maven (plain JDK)

```bash
mkdir -p out && javac -d out $(find src/main/java -name "*.java") && cp -R src/main/resources/. out/ && java -cp out edu.cs2001.hearthland.app.Main
```
(On Windows PowerShell: `javac -d out (Get-ChildItem -Recurse src/main/java -Filter *.java).FullName`,
then copy `src/main/resources` into `out` and run `java -cp out edu.cs2001.hearthland.app.Main`.)

Opening the project in an IDE: import it as a **Maven project** (IntelliJ IDEA: *Open → pom.xml*;
Eclipse: *Import → Existing Maven Project*) and run `edu.cs2001.hearthland.app.Main`.

## 3. Sample workflow (5 minutes)

1. Start the app. On the welcome screen, choose **New game** (`Ctrl/⌘+N`).
2. In the setup dialog, keep 4 players: one human and three computers, metropolis side **A**,
   "recommended first market" ticked. Optionally enter a seed (e.g. `2026`) to get a reproducible
   game. Click **Start**. Wrong input, such as an empty or duplicate name or a non-numeric seed,
   is listed in one message and the dialog stays open.
3. If a computer player starts, watch it play. Each bot step appears in the status bar and the
   **Game log** tab.
4. On your turn click **1. Produce resources**. Everyone draws one card, and you draw extra for
   your cities and metropolises.
5. Click a market card. Green cards are ones you can afford. Then click **Build selected
   card…** (or double-click the card). The build dialog shows exactly what is missing. If a
   single resource is missing, tick **Road exchange** and choose what to give. *Build* is only
   enabled when the build is legal.
6. Optionally click **Trade…**, choose a partner and what to give and receive. Invalid offers
   are explained and cannot be sent.
7. Click **End turn**. Open the **Players** tab: filter "Computers", sort by any column, select a
   row and click **Details**.
8. Save with **Game → Save As…** (`Ctrl/⌘+Shift+S`), take one more action, then open
   `sample-data/04-near-victory.json` (`Ctrl/⌘+O`). Because the game has unsaved changes, the app
   first asks whether to save, discard or cancel. In the loaded game it is Onur's turn and the
   resources are already produced: he needs one Settlement to win, so build it. The result screen shows the final standings and offers **Play again (same
   players)**, **New game…** or **Close** (the final table stays visible).
9. To see the hot-seat privacy screen, open `sample-data/03-hotseat-3p-sideB.json`, which has
   two human players. Each human's hand stays hidden until that player clicks **Show my hand**.
10. Open `sample-data/malformed/truncated.json`. The specific error is shown and the current
    game is kept.

Keyboard: `Ctrl/⌘+N` new game, `Ctrl/⌘+O` open, `Ctrl/⌘+S` save, `Ctrl/⌘+Shift+S` save as,
`F1` rules, `Ctrl/⌘+Q` exit. Every button is also reachable with Tab/Space.

## 4. Where data is stored

* Games are saved only when you choose **Save**/**Save As**. The default folder is
  **`~/Hearthland/saves`**, e.g. `/Users/<you>/Hearthland/saves` on macOS or
  `C:\Users\<you>\Hearthland\saves` on Windows. It is created on the first save; you can choose
  any other location in the file dialog.
* The first start needs no file: the app opens on the welcome screen.
* Format: UTF-8 JSON, documented in **[`docs/save-format.md`](docs/save-format.md)**. The file
  is written to a temporary file, verified, then moved atomically over the old one. A failed
  save never destroys the previous file. A file is fully validated before it replaces the
  running game.
* The app writes nothing else to disk: no settings or logs.

## 5. Sample data (`sample-data/`)

| File | Contents |
|---|---|
| `01-new-game-4p-sideA.json` | Fresh 4-player game (1 human, 3 computers); a computer starts, so the bots play right away |
| `02-midgame-4p-sideA.json` | Turn 14, 2 humans + 2 computers, Longest Road and Largest Army already claimed |
| `03-hotseat-3p-sideB.json` | 3 players (2 humans): metropolis side B, the 3-player box rule, and the handover screen |
| `04-near-victory.json` | Onur (human) has 6 VP and can afford a Settlement: shows the win and the result screen |
| `05-robber-demo.json` | The next event card is a Robber: building a Settlement makes players with too many cards discard |

`sample-data/malformed/` contains invalid files used to demonstrate error handling. Each one is
rejected without touching the current game:

| File | Message shown |
|---|---|
| `empty.json` | The file empty.json is empty. |
| `not-utf8.json` | The file not-utf8.json is not valid UTF-8 text. |
| `truncated.json` | Malformed JSON at line 48, column 17 … |
| `wrong-format.json` | … not a Hearthland save file … |
| `unsupported-version.json` | Unsupported save file version 7 … |
| `duplicate-card.json` | Card R-ORE-10 appears more than once … |
| `missing-card.json` | The saved game is missing cards: [R-ORE-10]. |
| `unknown-player.json` | Unknown player id 'X2'. |

The sample files are generated from seeded games by `src/test/java/.../tools/SampleDataGenerator.java`,
which also re-loads every file and checks the messages above.

## 6. Project structure

```
src/main/java/edu/cs2001/hearthland/
  app/          Main: starts Swing on the EDT
  model/        Domain classes: Card hierarchy, Player, Tableau, GameState, interfaces
  logic/        GameEngine (rules), GameFactory/CardFactory (setup), AwardResolver,
                MarketRules, StateValidator, GameSession
    effects/    The five event effects (EventEffect implementations)
    powers/     Metropolis powers (side A standard, four side-B powers)
    ai/         ComputerAgent (decisions) and ComputerTurnPlanner (what to build)
  persistence/  Json (reader/writer), GameStateCodec (state <-> JSON), GameFileStore (files)
  gui/          MainFrame, TablePanel, PlayersPanel, dialogs, custom-painted cards
src/main/resources/.../gui/rules.html   In-app rules panel
src/test/java/...                       JUnit tests + screenshot/sample-data tools
docs/                                    Report, UML, save format, test appendix, screenshots
sample-data/                             Example saves (valid and malformed)
```

## 7. Documentation

| Document | Path |
|---|---|
| Technical report (PDF) | `docs/report/Hearthland-Report.pdf` (editable source: `docs/report/report-template.html`; rebuild with `python3 docs/report/build_report.py`, which needs Google Chrome) |
| UML class diagrams (PlantUML + PNG/SVG) | `docs/uml/` |
| Save-file format | `docs/save-format.md` |
| Test appendix and raw test output | `docs/test-cases.md`, `docs/test-results/` |
| Design evaluation exercise | `docs/design-evaluation.md` |
| AI use statement | `docs/ai-use-statement.md` |
| Contribution table | `docs/contributions.md` |
| Demo video script | `docs/video-script.md` |
| Screenshots | `docs/screenshots/` |

## 8. Known limitations

* **Single computer only.** Multiplayer is hot-seat on one screen; there is no network play.
* **Hidden hands rely on discipline.** The handover screen hides the hand between human turns,
  but anyone at the keyboard could look during another human's turn. Save files store all hands
  in plain text.
* **Computer players are heuristic**, not strong: they score affordable builds, use the road
  exchange when it helps, and accept trades that do not hurt them. They never start trades.
* **Rule interpretations.** A few points the rulebook leaves open are decided as documented in
  the Rules tab ("Interpretations and limits"). For example, the road exchange may only produce a
  resource that is actually missing from the cost, and a declined trade does not use up the
  turn's trade.
* The four rule-summary cards of the physical box are not modelled as game objects. The rules are
  in the Rules tab instead.
* Window layout is designed for at least 1000×700 pixels. Smaller windows are not allowed; at the
  minimum size the table area scrolls.
* Interface language: English only.
