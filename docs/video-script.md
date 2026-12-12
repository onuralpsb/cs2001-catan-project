# Demonstration video script (target 17–18 minutes)

**Requirements covered:** the application starting, the main workflows, meaningful validation
failures, saving and reopening data, the OOP design in the source code, and both students
participating and naming the parts they implemented or tested. The video must show **actual
execution**, not only slides.

**Preparation**

* Build first: `mvn clean package`, then start with `java -jar target/hearthland.jar`.
* Open the IDE with these files ready in tabs: `Card.java`, `BuildingCard.java`, `City.java`,
  `BuildRule.java`, `EventCard.java`, `EventEffect.java`, `MetropolisPower.java`, `GameEngine.java`
  (`previewBuild`), `MainFrame.java` (inner classes), `PlayersPanel.java`, `GameFileStore.java`.
* Use a screen recorder at 1080p with both voices (or each student records their part and you
  join the clips).
* Speaker labels: **[O]** = Onur Alp Sabuncu, **[Ç]** = Çağrı Oyar. Swap segments if your final
  contribution table differs; each student should present the modules they own.

| Time | Speaker | Screen | What to say / do |
|---|---|---|---|
| 0:00–1:00 | O + Ç | Title slide or the README | Introduce yourselves by name and ID. Topic 50, the CATAN card game (2026). Explain the naming decision: the rules are implemented faithfully, but the app is called *Hearthland* and uses its own drawn cards. Java 21, Swing, Maven, no runtime libraries. |
| 1:00–2:00 | Ç | Terminal | `mvn clean package` (or show its end: tests pass, `hearthland.jar` built). Start the JAR. Show the welcome screen and point out that the first start needs no save file. |
| 2:00–3:30 | Ç | Setup dialog | **Validation failure:** clear one name, type a duplicate name and the seed `12x`, then click *Start game*. All errors appear in one message and nothing starts. Fix them: 4 players, 1 human, side A, seed 2026. Start. |
| 3:30–5:30 | O | Table | Bot turns run automatically (status bar + Game log). On your turn: **Produce**, then explain green cards (affordable). Click a card without selecting one first → *No card selected* error. Build a Road or Settlement. When an event is revealed, show it in the log. Point at the scoreboard update and the `*` in the window title (unsaved changes). |
| 5:30–7:00 | O | Build dialog | Choose a card you cannot afford. The dialog says *Missing: …*. Tick **Road exchange**, choose what to give, and *Build* becomes enabled. Explain: only for a missing cost resource, once per turn, rate from your roads. Try a City with no visible Settlement → specific error, nothing changes. |
| 7:00–8:00 | Ç | Trade dialog | Put the same resource on both sides → explained, button disabled. Make a valid offer, show the answer and the partner's extra card. Try a second trade → *only once per turn*. |
| 8:00–9:00 | Ç | Players tab | Filter *Computers*, sort by VP or name, select a row, click *Details*: the correct player is shown, because of `convertRowIndexToModel`. Click *Details* with no selection → error. |
| 9:00–10:30 | Ç | Save / open | *Save As…* into `~/Hearthland/saves`. Play one more action, then *Open* the saved file. The **save / don't save / cancel** dialog appears; choose *Cancel* first (nothing happens), then *Don't save*. The game is restored. Open `sample-data/malformed/truncated.json` → the error shows line and column, and the current game is kept. Briefly show the JSON file in a text editor (Unicode name `Çağrı`). |
| 10:30–11:30 | O | Hot-seat | Open `sample-data/03-hotseat-3p-sideB.json` (2 humans, side B). The handover screen hides the hand until *I am … — show my hand*. End the turn: the next human gets the handover screen. |
| 11:30–12:30 | O | Result screen | Open `sample-data/04-near-victory.json` (Onur's turn, resources already produced). Build the Settlement → 7 VP. The result screen shows the standings with *Play again (same players)*, *New game…*, *Close*. Choose *Play again*. |
| 12:30–14:30 | O | IDE: model | **Inheritance and abstract classes:** `Card` (abstract) → `ResourceCard`, `EventCard`, `BuildingCard` (abstract) → `Road`, `Settlement`, `City`, `Metropolis`, `Knight`. Show `City` overriding `getVictoryPoints`/`getProductionBonus`/`getBuildRule`/`placeInto`. **Polymorphism:** `Tableau.getBuildingPoints()` sums `getVictoryPoints()` through `BuildingCard` references. **Interfaces:** `BuildRule` with `FreePlacementRule` and `UpgradePlacementRule`. Show the UML diagram (`docs/uml/domain-model.png`). |
| 14:30–16:00 | Ç | IDE: logic + persistence | **Composition:** `EventCard` has an `EventEffect` (5 implementations); `Metropolis` has a `MetropolisPower` (standard + 4 side-B subclasses of the abstract `SideBPower`). **Atomic validation:** `GameEngine.previewBuild` checks everything before `build` changes anything. **Safe saving:** `GameFileStore.writeJson` → temp file, read back, atomic move. |
| 16:00–17:00 | O | IDE: GUI | **Swing event handling:** the private inner classes `MenuActionHandler`, `EngineChangeHandler`, `WindowCloseHandler` (`MainFrame`) and `ActionButtonHandler` (`TablePanel`). Bot turns use a `javax.swing.Timer`; save/load use a `SwingWorker`, so the EDT is never blocked. |
| 17:00–18:00 | Ç | Terminal + docs | Run `mvn test` (74 tests, 0 failures) or show the saved output. Mention the 60-game simulation and the GUI tests. **Design evaluation:** `git apply docs/design-evaluation/market-day-event.patch` adds a new event through `EventEffect`. Only one test fails (the printed composition), and after updating it there are 75 passing tests. The engine is unchanged. Close: each student names their modules and what they tested. |

**Checklist before uploading**

- [ ] Both students speak and say which parts they implemented and tested
- [ ] The app is started from the JAR during the video
- [ ] At least three validation failures are shown (setup, build, trade, no selection, malformed file)
- [ ] Save → change → reopen is shown, including the unsaved-changes dialog
- [ ] Inheritance, abstract class, polymorphism, interfaces, composition and Swing listeners are shown in code
- [ ] Length 15–20 minutes, and the app version matches the report and screenshots
