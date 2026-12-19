## Catan | Java desktop game

CS2001 • Object Oriented Programming with Java • Topic 50

| Team member | Student ID |
| --- | --- |
| Çağrı OYAR | 230201017 |
| Onur Alp Sabuncu | 230201045 |

### Problem and scope

The application supports three or four players sharing one computer. It tracks the board, resources and turn order, highlights legal placements and validates each action. Computer opponents use the same rules engine as human players.

![Figure 1. The released Swing application's welcome screen provides access to a new game, saved games and rules.](../screenshots/welcome.png)

Verified code revision acbc842. This release includes persistence and GUI fixes and a dice-statistics view. Java 21 is the compilation target. Verification used Windows, OpenJDK 26.0.2 and Maven 3.9.16.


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

### Placement check in GameEngine.checkBuild

~~~java
Building piece = type.create(p, location);
piece.getPlacementRule().check(state.getBoard(), p, location, PlacementContext.NORMAL);
~~~

The engine checks the turn and piece supply first. The selected rule may reject the target before payment. Only a successful check permits the build to proceed.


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
| Outcome | Three valid rolls were counted. An incorrect sum and a text event were ignored. Empty bins showed zero. Both journal tests and all 108 tests passed. |

Repeat with mvn -Dtest=JournalViewTest test. The control source, diff and logs are under docs/design-evaluation and docs/test-results.


## Test findings and limitations

Maven executed JUnit Jupiter 5.11.4 tests in a Windows desktop session and built the JAR. Counts are Surefire invocations, including each parameterized simulation seed.

| Coverage | Executed | Failures / errors / skipped |
| --- | --- | --- |
| Swing workflows | 17 | 0 / 0 / 0 |
| Full-game simulation seeds | 20 | 0 / 0 / 0 |
| Journal strategies | 2 | 0 / 0 / 0 |
| Other model, engine, JSON and file tests | 69 | 0 / 0 / 0 |
| Total | 108 | 0 / 0 / 0 |

### Baseline and correction

The upstream baseline produced one failure among 102 invocations on Windows. failedSaveKeepsThePreviousFile assumed that a directory could be made unwritable using a portable permission flag. The revised test directly induces invalid save data and verifies the old file, removing that platform assumption.

### Repeatable evidence

Run mvn test beside pom.xml. The complete method names and inputs appear in docs/test-cases.md. test-run.tsv and build logs retain actual results. GUI workflows use real Swing components with programmed dialog responses.

### Limits of the evidence

Twenty seeded games demonstrate completion for those runs. They do not exhaust all legal sequences or measure the computer opponent's strategic quality. GUI verification used Windows. Loading restores state, but does not preserve the future RNG sequence. No usability or performance measurement is claimed.


## Players, agents and card effects

The engine requests decisions through PlayerAgent. A human response comes from a dialog. ComputerAgent supplies the same kind of answer programmatically. Both choices pass through engine validation.

![Agents and cards](../uml/Players_and_Cards.svg)

### Card dispatch through GameContext

~~~java
card.play(this, choice == null ? DevCardChoice.NONE : choice);
~~~

GameEngine implements GameContext. The card receives the operations it needs through that interface. KnightCard moves the robber while WindfallCard requests resources. VictoryPointCard scores while held and cannot be played.

PolymorphismTest checks the five card types and uses a scripted agent to exercise the same discard contract as the computer player.


## Save validation under inconsistent input

Three additional tests reproduced invalid saves against a1b98a4. The initial persistence run failed exactly those three checks. The corrected release passes all 12 persistence tests in GameFileStoreTest.

| Input change | Earlier behavior | Current result |
| --- | --- | --- |
| Remove the Largest Army holder from the mid-game sample. | Ada’s score fell from 7 to 5 on load. | Reject the save. The original file still awards Ada 7 points. |
| Set setup dice to [6, 6]. | Accepted an impossible total of 12. | Reject the roll before the first normal turn. |
| Set developmentCardPlayed during setup and grant two free roads. | The setup state carried a card effect. | Reject the state even when the road allowance is zero. |

### Using the game’s own award rule

~~~java
Player holder = s.getAwardHolder(a).orElse(null);
Player expected = AwardResolver.resolve(holder, AwardResolver.values(s, a),
                                        a.getMinimum());
~~~

Validation compares the stored holder with the result of the same rule used during play. A sole eligible leader must hold the award. Ties preserve the incumbent when eligible. Without an incumbent, a tie may remain unclaimed. This check does not mutate the score or journal.

### How to reproduce

Run mvn -Dtest=GameFileStoreTest test from the project root. Compare the three failure lines in docs/test-results/before-fix.txt with the successful class result in clean-build.txt. Cases 19–21 give the input and expected outcome.


## Team contributions and review plan

Each student has one implementation, one testing and one documentation responsibility. The lead column follows repository authorship. Review assignments describe the division of work. The history records no separate peer approvals or hours worked.

| Task | Lead | Review assigned to | Repository evidence |
| --- | --- | --- | --- |
| Domain and rules engine | Onur Alp Sabuncu | Çağrı OYAR | 86b9556 · Building, GameEngine |
| Recovery and validation | Çağrı OYAR | Onur Alp Sabuncu | a1b98a4, acbc842 · GameFileStore, StateValidator |
| Production and game tests | Onur Alp Sabuncu | Çağrı OYAR | 86b9556 · ProductionTest, FullGameSimulationTest |
| Journal strategy and tests | Çağrı OYAR | Onur Alp Sabuncu | a1b98a4 · JournalView, JournalViewTest |
| Save format and setup guide | Onur Alp Sabuncu | Çağrı OYAR | 86b9556 · save-format.md, README.md |
| Report and regression evidence | Çağrı OYAR | Onur Alp Sabuncu | a1b98a4, acbc842 · report PDF, GameFileStoreTest |

### Development history

The onuralpsb account supplied the board model, rules and tests in 86b9556. The subsequent a1b98a4 commit added journal statistics, persistence fixes and release documentation under Çağrı OYAR. Commit acbc842 adds the three save regressions and shared validation changes.

### Review checks

For the rules review, trace a city upgrade from its selected vertex to its production count. For recovery, compare a valid score with a missing award and verify that the saved file survives a rejected replacement. The test appendix links both paths to executable checks.


## AI use, dependencies and sources

### Claude Code

Supported architecture planning, Java and test generation, sample data and initial documentation.

### OpenAI Codex / GPT

Assisted with implementation, debugging, test execution, diagrams and report preparation.

### Checks and corrections

The review reproduced three invalid saves, added regression tests and verified their rejection. Journal tests also check incorrect sums and empty frequency bins.

### Dependencies and assessment

The application uses Java SE, Swing and Java2D. The board is drawn in Java. JUnit Jupiter 5.11.4 is a test-only dependency under EPL-2.0. Maven resolves the plugins listed in pom.xml. The design and test evidence follow CS2001 General Project Requirements, sections 1–11.

### Evidence available with the source

| Question | Where to look |
| --- | --- |
| Which code was tested? | Commit acbc842 and the matching executable JAR. |
| What changed in the controlled exercise? | docs/design-evaluation/journal.diff and the HISTORY control source. |
| Which tests ran? | docs/test-results/test-run.tsv lists every case. The build logs include suite totals and final status. |

### References

[Project repository and history](https://github.com/onuralpsb/cs2001-catan-project)

[JUnit 5.11.4 license](https://github.com/junit-team/junit-framework/blob/r5.11.4/LICENSE.md)

[Publisher's game reference](https://www.catan.com/catan)


## Documented cases 01–07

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


## Documented cases 08–14

Observed results refer to assertions verified by actual JUnit execution. Full method names are matched by case ID in docs/test-cases.md.

| ID | Setup / input | Expected | Observed | Status |
| --- | --- | --- | --- | --- |
| 08 | Trade with the bank without a harbor | Give four cards and receive one | Resource counts matched | PASS |
| 09 | Have the partner decline a valid offer | Preserve both hands | Both hands unchanged | PASS |
| 10 | Click Roll in the GUI | Disable a second roll and enable building | Button states matched | PASS |
| 11 | Open an unaffordable build and cancel placement | Explain the cost and exit placement mode | Message and cancellation verified | PASS |
| 12 | Click outside highlighted placement targets | Do not apply a move | Illegal click had no effect | PASS |
| 13 | Filter the table and open player details | Details belong to the selected visible player | Expected player matched | PASS |
| 14 | Save, reopen, then load a broken file through the GUI | Restore valid save and preserve game after bad load | Round trip and recovery passed | PASS |


## Documented cases 15–21

Observed results refer to assertions verified by actual JUnit execution. Full method names are matched by case ID in docs/test-cases.md.

| ID | Setup / input | Expected | Observed | Status |
| --- | --- | --- | --- | --- |
| 15 | Earn the tenth point through the GUI | End the game and show standings | End state and standings verified | PASS |
| 16 | Write invalid savedAt over a valid save | Reject the write and retain the previous save | Error and previous file verified | PASS |
| 17 | Supply totals 2, 7, 12, an incorrect sum and a text event | Count three rolls and show zero for empty bins | All 11 bins and count matched | PASS |
| 18 | Ask two PlayerAgent implementations to discard four cards | Both return an affordable four-card selection | Both implementations met contract | PASS |
| 19 | Remove the earned Largest Army award from a seeded game | Reject load and write. Preserve the original score | Both operations rejected. Score preserved | PASS |
| 20 | Set both setup dice to six | Reject rolls before normal turns | Rejected with a dice error | PASS |
| 21 | Mark a card played in setup with two free roads, then zero | Reject both inconsistent states | Both loads rejected | PASS |
