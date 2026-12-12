# Test appendix: Hearthland (CS2001 Topic 50)

**Environment:** macOS (Apple Silicon), OpenJDK 21 (Homebrew `openjdk@21`), Apache Maven 3.10, JUnit Jupiter 5.11.4.
**Command:** `mvn clean test` (GUI tests need a display; with `-Dheadless=true` they are skipped).
**Run date:** 2026-12-12. **Result:** `Tests run: 74, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`.
The raw evidence is in [`test-results/mvn-test-output.txt`](test-results/mvn-test-output.txt), and
[`test-results/test-case-list.txt`](test-results/test-case-list.txt) gives one line per JUnit test with its duration.

Every case below is an automated JUnit test, so *Actual result* is what the assertions observed in
that run. Where a case checks that a rejected operation changes nothing, the test compares a full
JSON snapshot of the game state taken before and after the attempt (`TestFixtures.snapshot`).

## A. Core rules and model (JUnit, `model` + `logic`)

| ID | Test (class › method) | Input / steps | Expected result | Actual result | Status |
|---|---|---|---|---|---|
| C01 | GameSetupTest › fourPlayerSetupFollowsTheRules | New 4-player game, seed 3 | Each player: 2 resources, 1 road, 1 settlement, 1 VP. Deck 53, market 5, building deck 29, 4 metropolises, 7 events, empty box. The player holding `S-SETTLEMENT-1` starts. | All values as expected; StateValidator reports no problems | Pass |
| C02 | GameSetupTest › recommendedFirstMarketAndThreePlayerBox | New 3-player game with the recommended first market | Market = 2 Settlement, Knight, Road, City. Box = 1 unmarked starting settlement + 1 starting road. | As expected | Pass |
| C03 | GameSetupTest › setupValidationReportsEveryProblem | Names "Ada", " ada ", "" with all players computer; separately, only 2 players | One call lists *every* error: duplicate name, empty name, no human player. 2 players → "3 or 4 players", and the factory refuses to create the game. | All messages present; `IllegalArgumentException` thrown | Pass |
| C04 | GameSetupTest › sameSeedGivesTheSameGame | Two games, seed 123 | Identical state snapshots (reproducible games for demos) | Snapshots equal | Pass |
| C05 | ProductionAndTurnTest › phaseOrderIsEnforced | End the turn / build before production; produce twice | All three are rejected with nothing changed. A legal end of turn passes play clockwise, increments the turn and resets the once-per-turn flags. | As expected | Pass |
| C06 | ProductionAndTurnTest › activePlayerDrawsBonusForCitiesAndMetropolisesOthersDrawOne | Active player owns a City and a side-A Metropolis | Active player draws 1 + 1 + 2 = 4; every other player draws 1 | 4 and 1 | Pass |
| C07 | ProductionAndTurnTest › sideBMetropolisGivesOneExtra | Side-B Metropolis | Active player draws 1 + 1 = 2 | 2 | Pass |
| C08 | ProductionAndTurnTest › emptyResourceDeckIsRefilledFromTheDiscardPile | Resource deck empty, 2 cards in the discard pile | Discard pile reshuffled into the deck. If cards still run out, this is logged and the state stays valid. | Both log lines present; state valid | Pass |
| C09 | BuildTest › buildingASettlementPaysRevealsAnEventAndRefillsTheMarket | Exact Settlement cost, Settlement in the market | Settlement placed (2 VP). 4 cards go to the discard pile. An event is revealed, then the market refills to 5. | As expected; state valid | Pass |
| C10 | BuildTest › insufficientResourcesAreRejectedWithoutChangingAnything | City with 2 Grain + 2 Ore | Error "Missing: 1 Ore"; state snapshot unchanged | Message matched; snapshot identical | Pass |
| C11 | BuildTest › cityNeedsAVisibleSettlementAndCoversIt | Build a City, then a second City with no visible Settlement left | First City covers the settlement (1 VP → 2 VP). Second City rejected: "no visible Settlement". | As expected | Pass |
| C12 | BuildTest › metropolisNeedsACityAndSupplyIsSeparateFromTheMarket | Metropolis without a City, then with one | Rejected first; then built (3 VP). Supply 4 → 3 while the market keeps 5 cards. | As expected | Pass |
| C13 | BuildTest › roadExchangeRateDependsOnRoads (×5, parameterized) | 1, 2, 3, 4 and 6 roads; Knight paid with Brick instead of the missing Grain | Rate 4:1, 3:1, 2:1, 1:1, 1:1. Hand empty afterwards; exchange marked as used. | All 5 invocations pass | Pass |
| C14 | BuildTest › roadExchangeIsLimitedAndValidated | Too few cards; same type; a type you already have enough of; a type not in the cost; a second exchange in one turn | Each is rejected with a specific message ("needs 4 identical", "already have enough", "once per turn"). State unchanged by the rejections. | As expected | Pass |
| C15 | BuildTest › reachingSevenPointsOnYourTurnWinsAndStopsTheGame | Player at 6 VP builds a Settlement | Phase GAME_OVER, winner set; ending the turn is refused | As expected; state valid | Pass |
| C16 | BuildTest › cardNotInMarketIsRejected | Build the hidden top card of the building deck | "not available" | As expected | Pass |
| C17 | BuildTest › sideBMetropolisIsChosenAndItsPowerResolvesWhenBuilt | Side B, 2 knights, build Barracks | Draws 1 card per knight (2). VP = 3 + 2 (Largest Army). | As expected | Pass |
| C18 | AwardTest › longestRoadNeedsThreeRoadsAndMovesOnlyForMore | 2 roads, then 3; a rival ties, then exceeds | No holder at 2 roads; card at 3 (+2 VP). A tie keeps the holder; strictly more takes the card. | As expected | Pass |
| C19 | AwardTest › largestArmyNeedsTwoKnights | 1 knight, then 2 | Card awarded at 2 knights; hand limit 7 + 2 = 9 | As expected | Pass |
| C20 | AwardTest › sideBTiebreakMetropolisesWinTies | Two players tied on roads and knights; one builds Toll Gate | Toll Gate wins the Longest Road tie only; Largest Army stays with its holder | As expected | Pass |
| C21 | EventEffectTest › robberUsesSevenPlusKnightsAndHalvesRoundingDown | Hands of 9 (with 2 knights), 7, and 9 (no knights); then 10 with 2 knights | Limit 9 → safe; 7 → safe; 9 → discard 4; 10 over limit 9 → discard 5 (the rulebook example) | 9 / 7 / 5 / 5 cards left | Pass |
| C22 | EventEffectTest › invalidDiscardChoiceFallsBackToAutomaticChoice | Agent returns cards it does not own | Engine falls back to an automatic legal choice and logs it | As expected | Pass |
| C23 | EventEffectTest › charityTopPlayersGiveToLowerPlayers / charityDoesNothingWhenEveryoneIsTied | One leader vs. all players tied | Leader gives 1 chosen card to a chosen lower player; when all are tied nobody is asked | As expected | Pass |
| C24 | EventEffectTest › abundanceSkipsHoldersOfSpecialCards | P1 holds Largest Army | P1 draws 0, others draw 2 | 0 / 2 / 2 | Pass |
| C25 | EventEffectTest › harvestFestivalCountsOnlyVisibleSettlements | P1 has 3 visible settlements; P2's only settlement is covered by a City | 3 / 0 / 1 cards | As expected | Pass |
| C26 | EventEffectTest › newYearGivesOneCardAndReshufflesAllEvents | 2 events in the discard pile | Everyone draws 1; event deck back to 7, discard pile 0 | As expected | Pass |
| C27 | TradeTest › acceptedTradeMovesCardsAndPartnerDrawsOne | 3 Wool for 1 Ore, accepted | Cards move; partner draws 1 extra; a second trade in the same turn is refused ("only once per turn") | As expected | Pass |
| C28 | TradeTest › declinedTradeDoesNotUseUpTheTurnsTrade | Partner declines | Trade not used up; only the log changes | As expected | Pass |
| C29 | TradeTest › invalidOffersAreRejected | Trade with self, a gift, the same type on both sides, cards not owned, unknown partner, partner lacks cards | Every offer rejected and nothing changed; the partner is asked only about valid offers | As expected | Pass |
| C30 | MarketRulesTest › fiveIdenticalCardsAreShuffledBack / marketShrinksWhenTheBuildingDeckIsUsedUp | 5 Roads in the market; empty building deck | 5 identical cards are reshuffled into the deck and replaced (logged once). The market shrinks to 4 when the deck is empty and refills later. | As expected | Pass |
| C31 | PlayerTest (3 tests) | Names "  Çağrı Öz ", blank, 21 characters, "tab\there", id P9, 20 code points with an emoji; external `getHand().add`; removing Wool+Grain when only Wool+Ore are owned | Name trimmed / rejected / emoji name accepted; the hand and tableau lists are read-only from outside; a failed removal removes nothing | As expected | Pass |
| C32 | PolymorphismTest (5 tests) | Call methods through `Card`, `BuildingCard`, `BuildRule` and `MetropolisPower` references | Each subclass overrides its behaviour (VP, bonuses, placement rule, power); the card set has the printed composition (114 playable cards) | As expected | Pass |
| C33 | ResourceBundleTest (3 tests) | Bundle arithmetic, negative counts, printed costs | Immutable arithmetic is correct; negative counts are rejected; costs match the rulebook | As expected | Pass |
| C34 | FullGameSimulationTest › manyComputerGamesFinishWithAWinnerAndKeepAllInvariants | 60 seeded bot-only games (3/4 players, sides A/B) | Every game ends with the active player at ≥ 7 VP; StateValidator finds no problem after **every** action | 60/60 games valid | Pass |

## B. Persistence (JUnit, `persistence`)

| ID | Test | Input / steps | Expected result | Actual result | Status |
|---|---|---|---|---|---|
| P01 | GameFileStoreTest › saveAndLoadRestoresTheCompleteGame | Save a mid-game state (side B), then load it | Loaded snapshot identical; no temporary file left behind | As expected | Pass |
| P02 | GameFileStoreTest › unicodeNamesSurviveSaving | Names `Çağrı "Ç"`, `Onur 🎲`, `Ünal\Öz`; file name `ünicode.json` | Names survive exactly | As expected | Pass |
| P03 | GameFileStoreTest › utf8ByteOrderMarkIsAccepted | Valid save prefixed with a UTF-8 BOM | Loads normally | As expected | Pass |
| P04 | GameFileStoreTest › missingEmptyAndNonUtf8FilesAreReported | Missing file, empty file, Latin-1 bytes | "does not exist", "is empty", "not valid UTF-8" | As expected | Pass |
| P05 | GameFileStoreTest › malformedAndInconsistentSavesAreRejected | Truncated JSON; other `format`; version 2; duplicate card; missing card; unknown card `R-GOLD-01`; unknown phase value; unknown active player; turn number −3; `tradeUsed: "yes"` | Each rejected with its own message ("Malformed JSON", "not a Hearthland save", "Unsupported save file version 2", "more than once", "missing cards", "Unknown card id", "Unsupported value", "Unknown player", "out of range", "true/false") | All 10 messages matched | Pass |
| P06 | GameFileStoreTest › inconsistentAwardIsRejected / illegalBuildingStackIsRejected | Award held without the threshold; Metropolis directly on a Settlement | "holds Longest Road without 3 roads"; stack rejected | As expected | Pass |
| P07 | GameFileStoreTest › failedSaveKeepsThePreviousFile | Save into a path below a plain file; then overwrite a valid save while its folder is read-only | Both throw `IOException`; the previous file is unchanged and still loads | As expected | Pass |
| P08 | JsonTest (2 tests) | Quotes, backslash, Turkish letters, emoji, `\n \t \u0001`, `\ud83d\ude00`; malformed documents (missing value, duplicate key, trailing text, unterminated string, 1.5, 01, empty, 100-deep nesting) | Exact round trip with non-ASCII written as UTF-8; every malformed document rejected, with the line number reported | As expected | Pass |

## C. GUI workflows (JUnit driving real Swing components, `gui.GuiWorkflowTest`)

These tests open a real `MainFrame` and click real buttons, fill real dialogs and select rows in the
real `JTable` on the EDT. Only the standard message and file choosers are replaced by a scripted
`UiDialogs` implementation, which records each message for the assertions.

| ID | Test | Input / steps | Expected result | Actual result | Status |
|---|---|---|---|---|---|
| G01 | g01_newGameShowsTheTableAndOnlyProductionIsEnabled | Start a new game; click **Produce** | Before production only Produce is enabled. Afterwards: phase ACTION, Build enabled, Produce disabled, status "Resources produced." | As expected | Pass |
| G02 | g02_buildWithoutSelectionShowsAnError | Click **Build** with no card selected | Error "No card selected: Select a card in the market (or the metropolis supply) first." | Exact message | Pass |
| G03 | g03_successfulBuildUpdatesEveryView | Build a Settlement | VP 2; status "Built a Settlement…"; the scoreboard row updates; game marked dirty; title ends with `*` | As expected | Pass |
| G04 | g04_rejectedBuildShowsSpecificErrorAndChangesNothing | Second City with no visible Settlement | "Not allowed: A City must be built on top of a visible Settlement…"; state unchanged | As expected | Pass |
| G05 | g05_sortedAndFilteredTableActsOnTheRightPlayer | Filter "Computers", sort by name, select row 3, click **Details** | The selected model object is the right player (`convertRowIndexToModel`); details show "Deniz (Computer)" | As expected | Pass |
| G06 | g06_detailsWithoutSelectionShowsAnError | Click **Details** with no row selected | "No player selected: Select a player in the table first." | Exact message | Pass |
| G07 | g07_saveAndReloadRestoresTheGame | Save As (background SwingWorker), change the game, then Open | File exists; game clean after saving and dirty after the change; loaded state equals the saved one; status "Loaded demo.json." | As expected | Pass |
| G08 | g08_malformedFileIsReportedAndCurrentGameIsKept | Open a truncated JSON file | Error "Could not open saved game: Malformed JSON … The current game was not changed."; same session object; state unchanged | As expected | Pass |
| G09 | g09_unsavedChangesCanBeCancelledDiscardedOrSaved | Dirty game: answer Cancel, then Discard, then Save | Cancel → the action does not run. Discard → it runs. Save → the file is written first, then the action runs. | As expected | Pass |
| G10 | g10_computerPlayersTakeTheirTurnsAutomatically | Human ends the turn | 3 computer turns play automatically (Swing Timer) and control returns to the human | As expected | Pass |
| G11 | g11_hotSeatHidesTheHandUntilTheNextHumanConfirms | 2 humans + 1 bot | Handover screen shown and actions disabled until **Reveal**; after the turn ends the next human's handover screen appears | As expected | Pass |
| G12 | g12_setupFormValidatesNamesAndNumbers | Blank name, duplicate name, seed "12x"; then valid input | All errors listed in one message; then a valid setup (3 players, seed 2026, side B) | As expected | Pass |
| G13 | g13_buildDialogPreviewsLegalityIncludingTheRoadExchange | City with 1 Grain short; tick the exchange Wool → Grain | Status "Missing: 1 Grain" and Build disabled; with the exchange, Build is enabled; building gives 2 VP and clears the selection | As expected | Pass |
| G14 | g14_tradeDialogRejectsInvalidOffers | Empty offer; Wool on both sides; then Wool → Ore | Offer button disabled with an explanation ("both sides"); enabled for the valid offer | As expected | Pass |
| G15 | g15_resultScreenShowsStandingsAndPlayAgainRestarts | Player at 6 VP builds a Settlement; on the result screen choose **Play again**, then **Don't save** | Result screen text "&lt;name&gt; wins after … turns" with "1. &lt;name&gt; — 7 VP"; action buttons disabled; a new game starts with the same players and metropolis side | As expected | Pass |
| G16 | CardPainterTest › cardPaintingRespectsTheClipOfTheEnclosingComponent (headless) | Paint a 128 px card into an image whose clip is only 60 px wide | Card painted inside the clip; **no** pixel changed outside it | As expected (the test failed against the old code, see M03) | Pass |

## D. Manual checks (performed when preparing the submission)

| ID | Check | Expected | Actual | Status |
|---|---|---|---|---|
| M01 | `java -jar target/hearthland.jar` | Welcome screen appears; no console errors | Welcome screen shown (see `screenshots/01-welcome.png`) | Pass |
| M02 | Open each file in `sample-data/` | The 5 valid files load; each of the 8 files in `malformed/` shows its specific message (listed in the README) | Verified by `SampleDataGenerator`, which loads every file and prints the message | Pass |
| M03 | Show the table at the minimum window size 1000×700 | Layout managers reflow; the board scrolls; nothing paints over neighbouring panels | **First attempt failed:** card faces painted over the action panel and the hand bar, because `CardPainter` reset the clip with `setClip(null)`. Fixed by intersecting with and then restoring the parent clip; regression test G16 added. Re-checked: `screenshots/12-minimum-size.png` | Pass (after fix) |

**Total:** 34 core + 8 persistence + 16 GUI documented cases, covering all 74 JUnit test
executions, plus 3 manual checks.
