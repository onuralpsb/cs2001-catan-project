## Catan | Java desktop game

CS2001 • Object Oriented Programming with Java • Topic 50

| Team member | Student ID |

| --- | --- |

| Çağrı OYAR | 230201017 |

| Onur Alp Sabuncu | 230201045 |

### Problem and scope

The application supports three or four players sharing one computer. It tracks the board, resources and turn order, highlights legal placements and validates each action. Computer opponents use the same rules engine as human players.

![Figure 1. The released Swing application's welcome screen provides access to a new game, saved games and rules.](../screenshots/welcome.png)

Repository baseline 86b9556. This release includes persistence and GUI fixes and a dice-statistics view. Java 21 is the compilation target. Verification used Windows, OpenJDK 26.0.2 and Maven 3.9.16.


## Functional requirements

| Stage | User workflow and application behavior |

| --- | --- |

| Setup | Select 3–4 human/computer players and a standard or seeded random map. Each player places two settlements and adjacent roads. The second round reverses the order. |

| Normal turn | Roll for production or resolve the robber. Build, trade or use development cards when the active phase, cost and position permit. |

| Game end | The active player reaching 10 victory points on their own turn ends the game. GUI test G16 verifies the transition and standings. |

![Figure 2. Board view loaded from the mid-game fixture. Vertex and edge targets support distinct placement operations.](../screenshots/board.png)

For a repeatable inspection, open sample-data/02-midgame.json. Use New game to inspect setup. The Rules tab supplies the in-application rules reference.


## Architecture and state ownership

Packages separate player interaction, rule enforcement and persistent representation. A city upgrade can therefore be exercised through a mouse click and through a core-logic test without opening a window.

| Package | Responsibility | Examples |

| --- | --- | --- |

| app | Start the application and enter the Swing event-dispatch thread. | Main |

| model | Represent the board, players, resources, buildings, cards and contracts. | GameState, Building, PlacementRule |

| logic | Apply turn rules, costs, placement, production and computer decisions. | GameEngine, GameFactory, ComputerAgent |

| gui | Collect selections, draw the board, display feedback and refresh views. | MainFrame, BoardPanel, PlayersPanel |

| persistence | Read UTF-8, validate schema and relationships, reconstruct state and write safely. | GameFileStore, GameStateCodec, Json |

### Following a move

BoardPanel turns a click into a location selection. MainFrame forwards it with the current placement mode. The engine checks phase, ownership, cost and location before applying a change. Listeners then refresh the board, scoreboard and journal from the current state.

### Mutable state

Building stores immutable ownership and location. GameState holds phase and board state. Some setters remain public to support reconstruction by the loader. New callers must use GameEngine for normal moves so that validation remains centralized.


## Class model and OOP

The diagram selects actual placement and persistence classes from the release. Roads occupy edges. Settlements and cities occupy vertices. Their superclass shares ownership and location.

![Class diagram](../uml/Catan.svg)

### Relationships and dispatch

Building represents a piece and its production or score. PlacementRule decides whether a player may place it at a location. Road, Settlement and City override useful behavior. The engine calls their returned rules through the PlacementRule interface.

GameState contains a Board. GameEngine operates on this state. GameFileStore manages file operations, while GameStateCodec interprets the stored fields. PolymorphismTest visits all three Building subclasses and checks their values and rule types.


## Business rules and rejected actions

| Rule | Implementation decision | Evidence |

| --- | --- | --- |

| Production | A settlement produces 1 resource and a city 2 for an adjacent matching tile. The robber blocks its tile. | ProductionTest |

| Setup and building | A setup road touches the newest settlement. Normal builds require connectivity, distance, resources and available pieces. A city replaces its owner's settlement. | SetupTest, BuildTest |

| Seven and robber | Hands above seven discard half, rounded down. Normal actions wait until the robber is resolved. | RobberTest |

| Trading | The default bank rate is 4:1. Harbors can improve it. Another player may decline an offer. | TradeTest |

| Awards and victory | Longest road requires at least five connected roads. Largest army requires at least three knights. Victory is checked on the player's own turn. | AwardTest, VictoryTest |

### Boundary example

A test rolls 3 + 4 with hands of 9, 8 and 7 cards. The resulting sizes are 5, 4 and 7. The phase becomes MOVE_ROBBER, and building or ending the turn is rejected until it is resolved.

### Preserving valid state

An unaffordable build and a declined trade must preserve balances. Tests verify both the error and the relevant state before and after the operation. Illegal board clicks follow the same principle.


## Swing interface and event handling

![Figure 3. Players view. A selected view row is converted to a model row before opening details.](../screenshots/players.png)

### Correct selection after filtering

PlayersPanel uses JTable sorting and filtering. convertRowIndexToModel resolves the selected object. G13 exercises the filter, a missing-selection error and the details action.

### Feedback and responsiveness

MainFrame.MenuActionHandler is a private ActionListener class. BoardMouseHandler handles placement targets. Invalid locations, insufficient resources and cancellation produce visible feedback. Hot-seat handover hides the resource hand.

Swing updates run on the event-dispatch thread. SwingWorker performs file work. The computer-turn timer stops while a file operation is busy. The minimum window size is 1000 × 700.


## Persistence and recovery

Resuming a game requires the board, hands, deck, active player, unfinished phase, dice, awards and journal to be restored together. Stable player IDs express relationships.

| Checkpoint | Behavior |

| --- | --- |

| File and text | UTF-8 JSON with optional BOM, at most 2 MiB. Missing files and invalid text produce explanatory errors. |

| Schema | format is catan-save and version is 1. A present savedAt must be an ISO-8601 instant. Older v1 files may omit it. |

| Relationships | Player references, board indices, unique development-card ownership and game invariants are validated. |

| In-memory recovery | The reader constructs independent state. The frame installs it only after validation succeeds. |

| Disk replacement | A temporary file is reread and decoded before replacement. Atomic move is requested. Unsupported filesystems use regular replacement. |

### Two recovery checks

G14 loads a broken file through the GUI and checks that the active game survives. invalidTimestampCannotReplaceAValidSave attempts to replace a valid disk save with an invalid timestamp, then verifies the previous file.

The default folder is ~/Catan/saves. All four valid examples loaded and all six invalid fixtures were rejected. The unknown-player fixture was corrected to use active player P9. Closing or replacing a dirty game offers save, discard and cancel.


## Extra feature and design exercise

Game log → Dice statistics counts totals 2–12 across the table and shows the number of valid rolls. Its source is the latest 500 journal lines. Older rolls fall outside that retained window in a long game.

![Figure 4. Dice statistics derived from the mid-game save. The save schema required no new fields.](../screenshots/dice.png)

| Stage | Controlled intervention and observed result |

| --- | --- |

| Control | JournalView contained HISTORY only. The chronological-order test passed, 1/1. |

| Extension | DICE added another render(List<String>) implementation. LogPanel and the game engine required no changes between the control and intervention. |

| Outcome | Three valid rolls were counted. An incorrect sum and a text event were ignored. Empty bins showed zero. Both journal tests and all 105 tests passed. |

Repeat with mvn -Dtest=JournalViewTest test. The control source, diff and logs are under docs/design-evaluation and docs/test-results.


## Test findings and limitations

Maven executed JUnit Jupiter 5.11.4 tests in a Windows desktop session and built the JAR. Counts are Surefire invocations, including each parameterized simulation seed.

| Coverage | Executed | Failures / errors / skipped |

| --- | --- | --- |

| Swing workflows | 17 | 0 / 0 / 0 |

| Full-game simulation seeds | 20 | 0 / 0 / 0 |

| Journal strategies | 2 | 0 / 0 / 0 |

| Other model, engine, JSON and file tests | 66 | 0 / 0 / 0 |

| Total | 105 | 0 / 0 / 0 |

### Baseline and correction

The upstream baseline produced one failure among 102 invocations on Windows. failedSaveKeepsThePreviousFile assumed that a directory could be made unwritable using a portable permission flag. The revised test directly induces invalid save data and verifies the old file, removing that platform assumption.

### Repeatable evidence

Run mvn test beside pom.xml. The complete method names and inputs appear in docs/test-cases.md. test-run.tsv and build logs retain actual results. GUI workflows use real Swing components with programmed dialog responses.

### Limits of the evidence

Twenty seeded games demonstrate completion for those runs. They do not exhaust all legal sequences or measure the computer opponent's strategic quality. GUI verification used Windows. Loading restores state, but does not preserve the future RNG sequence. No usability or performance measurement is claimed.


## Team, AI tools and sources

| Task | Proposed lead | Proposed reviewer | Evidence |

| --- | --- | --- | --- |

| Domain model and OOP | Çağrı OYAR | Onur Alp Sabuncu | Building, PlacementRule, PolymorphismTest |

| Rules engine and logic tests | Onur Alp Sabuncu | Çağrı OYAR | GameEngine, ProductionTest, RobberTest |

| Swing, JTable and events | Çağrı OYAR | Onur Alp Sabuncu | MainFrame, PlayersPanel, GuiWorkflowTest |

| JSON persistence and recovery | Onur Alp Sabuncu | Çağrı OYAR | GameFileStore, GameStateCodec, GameFileStoreTest |

| Extra feature, experiment and report review | Çağrı OYAR | Onur Alp Sabuncu | JournalViewTest, journal.diff, report section 8 |

| Test evidence, UML and demo rehearsal | Onur Alp Sabuncu | Çağrı OYAR | test-run.tsv, class diagram, video-script.md |

### Claude

### OpenAI Codex / GPT

### Verification examples

### Dependencies and assessment

[Project repository and history](https://github.com/onuralpsb/cs2001-catan-project)

[JUnit 5.11.4 license](https://github.com/junit-team/junit-framework/blob/r5.11.4/LICENSE.md)

[Publisher's game reference](https://www.catan.com/catan)


## Documented cases 01–09

Observed results refer to assertions verified by actual JUnit execution. Full method names are matched by case ID in docs/test-cases.md.

| ID | Setup / input | Expected | Observed | Status |

| --- | --- | --- | --- | --- |

| 01 | Create a new island | 19 hexes, 54 vertices and 72 edges | 19 / 54 / 72 | PASS |

| 02 | Select a setup road away from the new settlement | Reject the disconnected road | Disconnected edge rejected | PASS |

| 03 | Visit Road, Settlement and City through Building references | Points and production are 0, 1, 2 with three rule types | Values and rule types matched | PASS |

| 04 | Place a settlement and city beside an 8. Roll 5 + 3 | Owners receive 1 and 2 resources, third player receives 0 | Hands 1 / 2 / 0 | PASS |

| 05 | Put the robber on an 8. Roll 4 + 4 | Adjacent buildings produce nothing | Both hands stayed at 0 | PASS |

| 06 | Roll 3 + 4 with hands of 9, 8 and 7 cards | Hands become 5, 4, 7. Enter robber phase | 5 / 4 / 7 and MOVE_ROBBER | PASS |

| 07 | Try to build without sufficient resources | Name missing resources and preserve state | Error and unchanged state verified | PASS |

| 08 | Trade with the bank without a harbor | Give four cards and receive one | Resource counts matched | PASS |

| 09 | Have the partner decline a valid offer | Preserve both hands | Both hands unchanged | PASS |


## Documented cases 10–18

Observed results refer to assertions verified by actual JUnit execution. Full method names are matched by case ID in docs/test-cases.md.

| ID | Setup / input | Expected | Observed | Status |

| --- | --- | --- | --- | --- |

| 10 | Click Roll in the GUI | Disable a second roll and enable building | Button states matched | PASS |

| 11 | Open an unaffordable build and cancel placement | Explain the cost and exit placement mode | Message and cancellation verified | PASS |

| 12 | Click outside highlighted placement targets | Do not apply a move | Illegal click had no effect | PASS |

| 13 | Filter the table and open player details | Details belong to the selected visible player | Expected player matched | PASS |

| 14 | Save, reopen, then load a broken file through the GUI | Restore valid save and preserve game after bad load | Round trip and recovery passed | PASS |

| 15 | Earn the tenth point through the GUI | End the game and show standings | End state and standings verified | PASS |

| 16 | Write invalid savedAt over a valid save | Reject the write and retain the previous save | Error and previous file verified | PASS |

| 17 | Supply totals 2, 7, 12, an incorrect sum and a text event | Count three rolls and show zero for empty bins | All 11 bins and count matched | PASS |

| 18 | Ask two PlayerAgent implementations to discard four cards | Both return an affordable four-card selection | Both implementations met contract | PASS |
