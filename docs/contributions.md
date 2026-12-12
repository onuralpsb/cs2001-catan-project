# Contribution table

**Team:** Onur Alp Sabuncu (230201045) · Çağrı Oyar (230201017)

The course requires both students to contribute to implementation, testing *and* documentation,
and to understand the whole application. The table below is the **planned allocation**. Each
student owns (can explain, debug and change) the modules listed under "Main contributor" and
reviews the other student's modules.

> **To complete before submission:** confirm or change the names, and fill in the *Evidence*
> column with concrete references: commit hashes from the repository, the test names you ran
> or wrote, and review notes (e.g. "reviewed `GameStateCodec`, asked for the duplicate-key check
> → added in commit abc123"). Contribution is judged from this evidence and from individual
> questioning, not from commit counts.

| # | Task or module | Main contributor | Reviewer | Evidence (to fill in) |
|---|---|---|---|---|
| 1 | Rules analysis: rulebook reading, rule interpretations, Rules tab (`rules.html`) | Onur | Çağrı | |
| 2 | Domain model: `Card` hierarchy, `BuildingCard` subclasses, `BuildRule` implementations, `Player`, `Tableau`, `SettlementSite`, `ResourceBundle` | Onur | Çağrı | `PolymorphismTest`, `PlayerTest`, `ResourceBundleTest` |
| 3 | Game setup and card set: `CardFactory`, `GameFactory`, `GameSetup` validation | Çağrı | Onur | `GameSetupTest` |
| 4 | Game engine: production, build validation (`previewBuild`), road exchange, trade, turn order, victory | Onur | Çağrı | `BuildTest`, `TradeTest`, `ProductionAndTurnTest` |
| 5 | Event effects (5 classes) and metropolis powers (side A + 4 side-B powers), `AwardResolver`, `MarketRules` | Çağrı | Onur | `EventEffectTest`, `AwardTest`, `MarketRulesTest` |
| 6 | Computer players: `ComputerAgent`, `ComputerTurnPlanner`; `StateValidator` and the 60-game simulation | Çağrı | Onur | `FullGameSimulationTest` |
| 7 | Persistence: JSON reader/writer, `GameStateCodec`, `GameFileStore` (temp file, verify, atomic move), save-format document | Çağrı | Onur | `JsonTest`, `GameFileStoreTest`, `docs/save-format.md` |
| 8 | GUI main window: `MainFrame` (menus, inner listener classes, unsaved-changes flow, SwingWorker, bot timer, result screen) | Onur | Çağrı | `GuiWorkflowTest` g01, g07–g11, g15 |
| 9 | GUI table and dialogs: `TablePanel`, card painting, `BuildDialog`, `TradeDialog`, `SetupDialog`, hot-seat handover | Onur | Çağrı | `GuiWorkflowTest` g02–g04, g12–g14; `CardPainterTest` |
| 10 | Players table (`JTable` with sorter/filter, `convertRowIndexToModel`), log and rules panels | Çağrı | Onur | `GuiWorkflowTest` g05, g06 |
| 11 | Test appendix, sample data (valid + malformed), screenshots | Çağrı | Onur | `docs/test-cases.md`, `sample-data/`, `docs/screenshots/` |
| 12 | UML diagrams, design-evaluation exercise | Onur | Çağrı | `docs/uml/`, `docs/design-evaluation.md` |
| 13 | Report, README, AI-use statement | Both | Both | |
| 14 | Demo video (both students appear and present their own modules) | Both | Both | |

## Repository

A Git repository is initialised in the project folder. Record progress with regular commits
(`git add …`, `git commit -m "…"`) and list the repository link or the `git log --oneline` output
here:

```
(paste repository URL or git log --oneline here)
```

## Review log (optional but recommended)

| Date | Reviewer | What was reviewed | Findings / changes |
|---|---|---|---|
| | | | |
