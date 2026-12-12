## Requirements 01–02

The assessment follows the instructor's CS2001 General Project Requirements. The student guide informed the extra feature and evidence. A separate official Topic 50 specification was not supplied, so topic-specific full compliance has not been established.

### 01  Language and application structure  •  Satisfied

| Criterion | Assessment and evidence |

| --- | --- |

| Java and JDK | Maven targets Java 21. Verification used Windows, OpenJDK 26.0.2 and Maven 3.9.16. |

| Packages | app, model, logic, gui and persistence separate startup, domain state, rules, UI and files. |

| State and collections | Fields are private. Building identity is immutable. GameState exposes some setters for engine and loader use, so callers must route normal moves through the engine. |

| Testability and build | Core operations run without clicks. README documents JAR launch, source builds, dependencies and IDE setup. |

### 02  Object-oriented design  •  Satisfied

| Criterion | Assessment and evidence |

| --- | --- |

| Encapsulation | Building has private final owner and location. ResourceBundle centralizes resource arithmetic. |

| Abstract domain hierarchy | Building has Road, Settlement and City subclasses, sharing state and overriding useful behavior. |

| Polymorphism | The engine calls production through Building references. PlacementRule dispatches checks to three concrete rules. |

| Interfaces and composition | PlacementRule and PlayerAgent have useful implementations. GameState contains Board and players. Report section 4 explains the UML. |


## Requirements 03–04

### 03  Swing and event handling  •  Satisfied

| Criterion | Assessment and evidence |

| --- | --- |

| Screens and layout | Board, Players, Game log and Rules use layout managers. BoardPanel draws the island. The minimum window is 1000 by 700. |

| Table and scrolling | PlayersPanel provides sorting, filtering and scrolling. View-to-model conversion resolves selected players. |

| Handlers and feedback | Private MenuActionHandler implements ActionListener. GUI tests cover invalid targets, cost messages, cancellation and missing selections. |

| Refresh and EDT | Listeners refresh dependent views. SwingWorker handles files. The bot timer pauses during file work. Hot-seat handover hides the hand. |

### 04  Validation and consistency  •  Satisfied

| Criterion | Assessment and evidence |

| --- | --- |

| Inputs and rules | Setup and engine validation cover names, seed, selections, costs, placement and invalid sequences. |

| References | Player IDs, location indices and development-card ownership are checked when decoding saves. |

| Rejected operations | BuildTest and TradeTest check that rejected actions preserve balances. File and rule errors reach understandable UI messages. |


## Requirements 05–06

### 05  Saving, loading and recovery  •  Satisfied

| Criterion | Assessment and evidence |

| --- | --- |

| Meaningful state | Version-1 UTF-8 JSON up to 2 MiB restores board, hands, deck, phase, dice, awards, winner and journal. The format is documented. |

| First use and load errors | Welcome screen works without a save. Missing, empty, malformed and unsupported files are handled. Independent state is validated before installation. |

| Safe writes | Temporary file is reread and validated before replacement. Atomic move is requested, with regular replacement when unsupported. |

| Unsaved changes | Replacing or closing a dirty game offers save, discard and cancel. |

### 06  AI, attribution and individual understanding  •  Partially verified

| Criterion | Assessment and evidence |

| --- | --- |

| Disclosure | Claude and Codex/GPT purposes and concrete verification examples are documented. |

| Dependencies and sources | JUnit Jupiter 5.11.4 is test-only and licensed under EPL-2.0. Java2D draws the board. Sources are linked in the report. |

| Individual understanding | Both students must explain, trace and modify the code during assessment. Their individual ability has not yet been observed. |


## Requirements 07–08

### 07  Teamwork and contribution evidence  •  Partially verified

| Criterion | Assessment and evidence |

| --- | --- |

| Team identity | Both names and student IDs are present in README and report. |

| History and allocation | Two upstream commits use the same account. A balanced responsibility table identifies module evidence. Actual individual work and peer reviews require team confirmation. |

### 08  Testing and design evaluation  •  Satisfied

| Criterion | Assessment and evidence |

| --- | --- |

| Documented cases | 18 cases include setup, expected result, observed result and status, covering logic, GUI, boundaries and invalid operations. |

| Repeatable tests | 105 tests passed, including 17 Swing workflows and 20 seeded full games. Code and repeat instructions are included. |

| Controlled extension | HISTORY passed as the control. DICE was added through the same JournalView abstraction. Both strategy tests and the full suite passed. Raw evidence and diff are retained. |


## Requirements 09–11

### 09  Submission package  •  Video pending

| Criterion | Assessment and evidence |

| --- | --- |

| Project and data | Sources, resources, pom.xml, JAR, launcher, README and four valid/six invalid fixtures are packaged together. |

| Report and evidence | 10-page report plus two appendix pages, UML, screenshots, tests, design exercise and statements are included. |

| Video and channel | The required 15–20-minute two-person recording is pending. An 18-minute script is supplied. Submission to the course channel is pending. |

### 10  Report and demonstration content  •  Report ready, video pending

| Criterion | Assessment and evidence |

| --- | --- |

| Report scope | Problem, requirements, architecture, UML/OOP, GUI, rules, persistence, testing, design exercise, limitations and contributions are covered. |

| Demonstration | The script covers launch, workflows, validation failures, save/reopen, source design and a small live change. Recording and participation still require verification. |

### 11  Final checks  •  Partially verified

| Criterion | Assessment and evidence |

| --- | --- |

| Clean extraction | The code release built with 105/105 tests passing after extraction. The bundled JAR opened a Catan window and launcher preflight passed. This English revision changes documentation and launcher filename. |

| Package contents | IDE state, .git, local Maven repository and target are excluded. All four valid fixtures loaded and all six invalid fixtures were rejected. |

| Version and understanding | Screenshots and test evidence match the code. Video/version consistency and both students' individual explanations remain to be verified. |
