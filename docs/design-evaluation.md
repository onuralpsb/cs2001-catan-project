# Design-evaluation exercise: adding a new event card through `EventEffect`

**Requirement (CS2001 §8):** add or change a subtype, rule or strategy through the existing
abstraction, rerun the relevant tests, and explain which classes changed and why.

**Exercise chosen:** add a new event card, **Market Day** ("every player with fewer than 3
resource cards draws 1 card"), as a *house-rule variant*. Event cards are a good test of the
design. The engine resolves every event only through the `EventEffect` interface, and each
`EventCard` is *composed* with one effect object:

```java
public final class EventCard extends Card {
    private final EventEffect effect;          // composition: the card has-an effect
    public void resolve(GameContext context) { effect.resolve(context); }
}
```

The exercise was carried out on a separate copy of the project so that the submitted game
stays faithful to the printed rules. All evidence is kept in
[`design-evaluation/`](design-evaluation/):

| File | Contents |
|---|---|
| `market-day-event.patch` | The complete change as a patch against the submitted code. `git apply docs/design-evaluation/market-day-event.patch` reproduces it. |
| `run1-original-tests.txt` | `mvn test` output after the production change, with the test suite as it was at that moment |
| `run2-production-change-only.txt` | Same, against the final submitted test suite (after the improvement described in step 4) |
| `run3-after-test-update.txt` | `mvn test` output after adding the new test and updating the composition test: **75 tests, 0 failures** |
| `run4-old-save-in-variant.txt` | Result of loading an existing version-1 save file in the variant |

The project was renamed from *Catan* to *Catan* (package `edu.cs2001.catan`) after the
exercise, so all four runs were recorded again on 12 December 2026 against the renamed code,
in the same order and on a fresh copy. For `run1` the two original assertions
(`assertEquals(7, …)`, see step 4) were put back temporarily. The results are the same as in
the first recording.

## 1. Prediction before the change

Before writing any code we listed what *should* need to change if the design is right:

* **New:** one class implementing `EventEffect`.
* **Changed:** `CardFactory`, the only place that knows which cards are in the box.
* **Unchanged:** `GameEngine`, `GameState`, `EventCard`, the persistence code (cards are stored
  by id and the codec takes them from `CardFactory`), the GUI (event cards are painted from
  `getName()`/`getRulesText()`) and the computer players.
* **Expected test failures:** only tests that pin the printed card composition.

A search for code that depends on concrete event classes (`instanceof …Effect`, hard-coded
event ids) found nothing outside `CardFactory`.

## 2. The change

**New class:** `logic/effects/MarketDayEffect.java` (≈40 lines):

```java
public final class MarketDayEffect implements EventEffect {
    public static final int THRESHOLD = 3;
    public String getTitle()     { return "Market Day"; }
    public String getRulesText() { return "Every player with fewer than 3 resource cards in hand draws 1 resource card."; }
    public void resolve(GameContext context) {
        for (Player p : context.getPlayersFromActive()) {
            if (p.getHandSize() < THRESHOLD) {
                int n = context.drawResources(p, 1);        // reshuffles the discard pile if needed
                context.log("Market Day: " + p.getName() + " draws " + n + " resource card(s).");
            }
        }
    }
}
```

**Changed class:** `logic/CardFactory.java`, one import and one line:

```java
events.add(new EventCard("E-MARKETDAY", new MarketDayEffect()));
```

## 3. Rerunning the tests (before touching any test)

`run1-original-tests.txt`: **74 tests, 3 failures**, all of them the assertion
`expected: <7> but was: <8>`:

| Failing test | What it checks | Was the failure correct? |
|---|---|---|
| `PolymorphismTest.cardSetHasTheOfficialComposition` | The box has exactly the printed composition (7 events, 114 cards) | **Yes.** The variant is no longer the printed game, so the test is right to fail. |
| `GameSetupTest.fourPlayerSetupFollowsTheRules` | The event deck holds every event card after setup | **No, a brittle test.** It wrote the number 7 instead of "all event cards". |
| `EventEffectTest.newYearGivesOneCardAndReshufflesAllEvents` | New Year reshuffles *all* events back into the deck | **No, same reason.** |

All other 71 tests passed unchanged, including the 60-game simulation that checks every
invariant after every action (so Market Day was revealed and resolved in real games), the
save/load round trip, and all GUI workflow tests. **No class in `model`, `persistence`, `gui`
or the engine had to change.**

## 4. What we learned and changed in the submitted code

The two brittle tests were rewritten to *derive* the expected number from the card set, while
the composition test keeps its exact printed number on purpose:

```java
assertEquals(CardFactory.createCardSet(MetropolisSide.A).events().size(), s.getEventDeck().size(),
        "all event cards are back in the deck");
```

This improvement is part of the submitted project. `run2-production-change-only.txt`
confirms the effect: with the same production change, the final test suite now reports
**exactly one** failure, in the composition test, which is the only test that should notice a
new card.

## 5. Completing the variant

In the exercise copy we then:

* added `EventEffectTest.marketDayGivesOneCardToPlayersWithFewerThanThree`. It covers the
  boundary (exactly 3 cards → nothing) and repeated resolution (a player below 3 draws again);
* updated the composition test to 7 + 1 events and 115 cards, with a comment naming the house
  rule.

`run3-after-test-update.txt`: **Tests run: 75, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS.**

## 6. A consequence found by the exercise: saved games

`run4-old-save-in-variant.txt`:

```
SaveFormatException: The saved game is missing cards: [E-MARKETDAY].
```

A version-1 save does not contain the new card, so the loader correctly refuses it instead of
silently producing a deck without Market Day. This is the intended behaviour of the "validate
before replacing state" rule, but it means a real release of this variant must also:

1. increase `GameStateCodec.VERSION` to 2, so the message says *unsupported version* rather
   than *missing card*; and
2. optionally migrate version-1 files by putting `E-MARKETDAY` into the event deck at a
   random position.

## 7. Summary of changed classes and why

| Class | Change | Why |
|---|---|---|
| `MarketDayEffect` (new) | Implements `EventEffect` | The new rule lives in its own class (open/closed principle) |
| `CardFactory` | +1 card | The single place that defines the contents of the box |
| `EventEffectTest` | +1 test (variant only); derived count (adopted) | Cover the new effect; remove brittleness |
| `GameSetupTest` | Derived count (adopted) | Remove brittleness |
| `PolymorphismTest` | 7 → 8 events, 114 → 115 cards (variant only) | It pins the printed composition, and the variant deliberately changes it |
| `GameEngine`, `GameState`, `EventCard`, `Json`, `GameStateCodec`, `GameFileStore`, all GUI classes | **none** | They depend only on `Card`/`EventCard`/`EventEffect`, never on concrete effects |

The exercise supports the claim in the report that new event rules are added without touching
the engine. It also showed two limits honestly: two tests were brittle (now fixed), and a
change to the card set requires a save-format version bump.

## 8. Earlier example from development: side-B metropolis powers

During development the second metropolis side (side B: four different powers) was implemented
the same way, through the `MetropolisPower` interface and the abstract `SideBPower` class:

* four new classes (`RoadSurveyPower`, `RoadTiebreakPower`, `KnightMusterPower`,
  `ArmyTiebreakPower`);
* `CardFactory.metropolisPower(number, side)` chooses the power for each card;
* `AwardResolver` asks `MetropolisPower.getTiebreakAward()` instead of testing for concrete
  classes;
* the engine calls `Metropolis.onBuilt`, which delegates to the power.

Tests: `BuildTest.sideBMetropolisIsChosenAndItsPowerResolvesWhenBuilt`,
`AwardTest.sideBTiebreakMetropolisesWinTies`, `ProductionAndTurnTest.sideBMetropolisGivesOneExtra`,
`PolymorphismTest.metropolisPowersImplementTheirSide`. This is described as part of normal
development, not as the controlled exercise above.

## 9. Practice for the live modification during assessment

Small changes the examiner might ask for, where to make them, and which test shows the effect:

| Request | Where | Check with |
|---|---|---|
| Change the winning score to 8 | `GameState.WINNING_POINTS` | `BuildTest.reachingSevenPointsOnYourTurnWinsAndStopsTheGame` fails until it is updated |
| Change the Robber limit base from 7 to 8 | `Player.BASE_HAND_LIMIT` (used by `getHandLimit`) | `EventEffectTest.robber…`, `AwardTest.largestArmyNeedsTwoKnights` |
| Make Longest Road need 4 roads | `Award.LONGEST_ROAD` threshold | `AwardTest.longestRoadNeedsThreeRoadsAndMovesOnlyForMore` |
| Add a column "Knights" to the Players table | `PlayersTableModel` (column names + `getValueAt`) | Run the app, sort by the new column; `GuiWorkflowTest.g05` still passes |
| Make computer players refuse all trades | `ComputerAgent.respondToTrade` | `GuiWorkflowTest.g10`, `TradeTest` (uses `ScriptedAgent`, so unaffected) |
| Apply the Market Day exercise live | `git apply docs/design-evaluation/market-day-event.patch` | `mvn test` → 75 tests pass |

Debugging tip: every rule check is in `GameEngine.previewBuild` or `validateTrade`, both of
which run before anything changes. A breakpoint there shows why an action was rejected.
