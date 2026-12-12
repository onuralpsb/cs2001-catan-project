# Test appendix — Catan

Tests use JUnit 5 and run with `mvn test`. In a headless environment, run `mvn test -Dheadless=true`;
the Swing workflow tests are skipped automatically when no display is available.

## A. Board and game rules

| Area | Coverage |
|---|---|
| Board | 19 hexes, 54 vertices, 72 edges; terrain, number tokens, harbors; standard and random map generation; red-number spacing |
| Setup | Forward then reverse settlement placement; distance rule; roads must touch the new settlement; starting resources |
| Production | Dice values, settlement/city yield, robber blocking, bank shortage handling |
| Building | Resource costs, road connection, opponent interruption, distance rule, city upgrade, piece limits, legal placement |
| Robber | Seven discard limit, invalid discard recovery, movement and stealing eligibility |
| Trading | Bank rates from harbors and player offers; invalid offers are rejected |
| Development cards | Purchase, Knight, Monopoly, Windfall, Road Builders, hidden Victory Points, one-card-per-turn limit |
| Awards and victory | Longest Road network/ties/cuts, Largest Army, 10-point win and active-turn condition |
| Simulation | Seeded computer games finish with a winner while preserving state invariants |
| Model | Resource arithmetic, board pieces, card kinds and shared player-agent interfaces |

## B. Persistence

`GameFileStoreTest` covers full-state save/load, Unicode names, UTF-8 BOM handling, empty/missing/
invalid files, malformed JSON, unknown references, duplicate/missing development cards, inconsistent
states and failed writes that must leave the old save intact. `JsonTest` covers escaping,
round-tripping Unicode and malformed JSON.

## C. GUI workflows

`GuiWorkflowTest` drives actual Swing controls on the event-dispatch thread. It covers new-game setup,
board placement, dice, roads and settlements, illegal placements, robber movement, player/bank trades,
development cards, computer turns, hot-seat handover, player details, save/load and the win screen.
It is skipped in headless mode.

## D. Current run

Verified with Java 21 using `mvn -Dheadless=true test`: **102 tests discovered, 85 passed, 0 failed,
17 GUI tests skipped** because headless mode was requested. The GUI workflow tests also passed in an
interactive desktop run during development; this environment could not repeat that run because its
Swing process aborted while starting the GUI test class.
