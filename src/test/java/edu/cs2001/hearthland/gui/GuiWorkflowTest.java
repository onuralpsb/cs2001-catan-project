package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.logic.BuildRequest;
import edu.cs2001.hearthland.logic.GameFactory;
import edu.cs2001.hearthland.logic.GameSetup;
import edu.cs2001.hearthland.logic.PlayerSpec;
import edu.cs2001.hearthland.logic.ResourceExchange;
import edu.cs2001.hearthland.logic.TestFixtures;
import edu.cs2001.hearthland.logic.ai.ComputerAgent;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerKind;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.TurnPhase;
import edu.cs2001.hearthland.persistence.GameFileStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Automated GUI workflow tests. They drive the real Swing components (buttons, dialogs, the
 * JTable) on the event-dispatch thread; only the standard message/file dialogs are replaced by
 * {@link ScriptedUiDialogs}. Skipped automatically in a headless environment.
 */
class GuiWorkflowTest {

    @TempDir
    Path dir;
    private ScriptedUiDialogs dialogs;
    private MainFrame frame;

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "GUI tests need a display");
        dialogs = new ScriptedUiDialogs();
        frame = onEdt(() -> {
            MainFrame f = new MainFrame(dialogs, new GameFileStore());
            f.setBotDelayMs(1);
            f.setHumanAgent(new ComputerAgent()); // no modal decision dialogs during tests
            return f;
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (frame != null) {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    static <T> T onEdt(Callable<T> work) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                result.set(work.call());
            } catch (Exception e) {
                error.set(e);
            }
        });
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private void run(Runnable r) throws Exception {
        onEdt(() -> {
            r.run();
            return null;
        });
    }

    private void waitUntil(Callable<Boolean> condition, String what) throws Exception {
        long end = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < end) {
            if (onEdt(condition)) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out waiting for: " + what);
    }

    /** Human P1 active in the action phase with an empty hand. */
    private GameState preparedState() {
        GameState s = TestFixtures.newState(4, MetropolisSide.A, 99);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        return s;
    }

    @Test
    void g01_newGameShowsTheTableAndOnlyProductionIsEnabled() throws Exception {
        GameSetup setup = TestFixtures.setup(4, MetropolisSide.A);
        run(() -> frame.startNewGame(setup));
        waitUntil(() -> frame.getSession().getState().getActivePlayer().isHuman(), "human turn");
        assertTrue(onEdt(() -> frame.getTable().produceButton.isEnabled()));
        assertFalse(onEdt(() -> frame.getTable().buildButton.isEnabled()));
        assertFalse(onEdt(() -> frame.getTable().endTurnButton.isEnabled()));
        run(() -> frame.getTable().produceButton.doClick());
        assertEquals(TurnPhase.ACTION, onEdt(() -> frame.getSession().getState().getPhase()));
        assertTrue(onEdt(() -> frame.getTable().buildButton.isEnabled()));
        assertFalse(onEdt(() -> frame.getTable().produceButton.isEnabled()));
        assertEquals("Resources produced.", onEdt(frame::getStatusText));
    }

    @Test
    void g02_buildWithoutSelectionShowsAnError() throws Exception {
        run(() -> frame.openState(preparedState(), new Random(1), null));
        run(() -> frame.getTable().buildButton.doClick());
        assertEquals(List.of("No card selected: Select a card in the market (or the metropolis supply) first."),
                dialogs.errors);
    }

    @Test
    void g03_successfulBuildUpdatesEveryView() throws Exception {
        GameState s = preparedState();
        Player me = s.getActivePlayer();
        String id = TestFixtures.ensureInMarket(s, BuildingType.SETTLEMENT);
        TestFixtures.give(s, me, BuildingType.SETTLEMENT.getCost());
        run(() -> frame.openState(s, new Random(1), null));
        run(() -> frame.performBuild(BuildRequest.of(id)));
        assertEquals(2, s.getVictoryPoints(me));
        assertTrue(onEdt(frame::getStatusText).startsWith("Built a Settlement"));
        PlayersPanel pp = frame.getPlayersPanel();
        int modelRow = s.getPlayers().indexOf(me);
        assertEquals(2, onEdt(() -> pp.model.getValueAt(modelRow, 3)), "scoreboard refreshed");
        assertTrue(onEdt(() -> frame.getSession().isDirty()));
        assertTrue(onEdt(() -> frame.getTitle().endsWith("*")));
    }

    @Test
    void g04_rejectedBuildShowsSpecificErrorAndChangesNothing() throws Exception {
        GameState s = preparedState();
        String id = TestFixtures.ensureInMarket(s, BuildingType.CITY);
        TestFixtures.give(s, s.getActivePlayer(), ResourceBundle.of(ResourceType.GRAIN, 2, ResourceType.ORE, 3));
        run(() -> frame.openState(s, new Random(1), null));
        String before = TestFixtures.snapshot(s);
        // the starting settlement is the only site, so first build a city on it, then try a second one
        run(() -> frame.performBuild(BuildRequest.of(id)));
        String second = onEdt(() -> TestFixtures.ensureInMarket(s, BuildingType.CITY));
        String afterFirst = TestFixtures.snapshot(s);
        run(() -> frame.performBuild(BuildRequest.of(second)));
        assertFalse(before.equals(afterFirst));
        assertTrue(dialogs.errors.get(0).startsWith("Not allowed: A City must be built on top of a visible Settlement"),
                dialogs.errors.toString());
        assertEquals(afterFirst.replaceAll("(?s)\"log\".*", ""), TestFixtures.snapshot(s).replaceAll("(?s)\"log\".*", ""));
    }

    @Test
    void g05_sortedAndFilteredTableActsOnTheRightPlayer() throws Exception {
        GameState s = preparedState();
        run(() -> frame.openState(s, new Random(1), null));
        PlayersPanel pp = frame.getPlayersPanel();
        run(() -> pp.filter.setSelectedIndex(2)); // computers only
        assertEquals(3, onEdt(() -> pp.table.getRowCount()));
        run(() -> pp.table.setRowSelectionInterval(0, 0));
        Player selected = onEdt(pp::getSelectedPlayer);
        assertEquals(PlayerKind.COMPUTER, selected.getKind());
        int modelRow = onEdt(() -> pp.table.convertRowIndexToModel(0));
        assertSame(s.getPlayers().get(modelRow), selected);
        run(() -> pp.table.getRowSorter().toggleSortOrder(1)); // sort by name
        run(() -> pp.table.setRowSelectionInterval(2, 2));
        Player last = onEdt(pp::getSelectedPlayer);
        assertEquals("Deniz", last.getName(), "sorted by name: Bora, Cem, Deniz");
        run(pp::showDetails);
        assertTrue(dialogs.infos.get(0).contains("Deniz (Computer)"));
    }

    @Test
    void g06_detailsWithoutSelectionShowsAnError() throws Exception {
        run(() -> frame.openState(preparedState(), new Random(1), null));
        run(() -> frame.getPlayersPanel().detailsButton.doClick());
        assertEquals(List.of("No player selected: Select a player in the table first."), dialogs.errors);
    }

    @Test
    void g07_saveAndReloadRestoresTheGame() throws Exception {
        GameState s = preparedState();
        run(() -> frame.openState(s, new Random(1), null));
        run(() -> frame.getSession().markDirty());
        Path file = dir.resolve("demo.json");
        dialogs.saveAnswer = file;
        run(() -> frame.saveAs(null));
        waitUntil(() -> !frame.isBusy(), "save finished");
        assertTrue(Files.exists(file));
        assertFalse(onEdt(() -> frame.getSession().isDirty()));
        String saved = TestFixtures.snapshot(s);
        run(() -> frame.getTable().endTurnButton.doClick());
        assertTrue(onEdt(() -> frame.getSession().isDirty()));
        run(() -> frame.load(file));
        waitUntil(() -> !frame.isBusy(), "load finished");
        GameState loaded = onEdt(() -> frame.getSession().getState());
        assertEquals(saved.replaceAll("(?s)\"log\".*", ""), TestFixtures.snapshot(loaded).replaceAll("(?s)\"log\".*", ""));
        assertEquals("Loaded demo.json.", onEdt(frame::getStatusText));
    }

    @Test
    void g08_malformedFileIsReportedAndCurrentGameIsKept() throws Exception {
        GameState s = preparedState();
        run(() -> frame.openState(s, new Random(1), null));
        Object sessionBefore = onEdt(frame::getSession);
        String before = TestFixtures.snapshot(s);
        Path bad = Files.writeString(dir.resolve("bad.json"), "{\"format\": \"hearthland-save\", \"version\": 1,");
        run(() -> frame.load(bad));
        waitUntil(() -> !frame.isBusy(), "load finished");
        assertTrue(dialogs.errors.get(0).startsWith("Could not open saved game: Malformed JSON"), dialogs.errors.toString());
        assertTrue(dialogs.errors.get(0).contains("The current game was not changed."));
        assertSame(sessionBefore, onEdt(frame::getSession));
        assertEquals(before, TestFixtures.snapshot(s));
    }

    @Test
    void g09_unsavedChangesCanBeCancelledDiscardedOrSaved() throws Exception {
        run(() -> frame.openState(preparedState(), new Random(1), null));
        run(() -> frame.getSession().markDirty());
        boolean[] ran = {false};
        dialogs.saveAnswers.add(UiDialogs.SaveChoice.CANCEL);
        run(() -> frame.runAfterUnsavedCheck(() -> ran[0] = true));
        assertFalse(ran[0], "cancel keeps the current game");
        dialogs.saveAnswers.add(UiDialogs.SaveChoice.DISCARD);
        run(() -> frame.runAfterUnsavedCheck(() -> ran[0] = true));
        assertTrue(ran[0]);
        ran[0] = false;
        dialogs.saveAnswers.add(UiDialogs.SaveChoice.SAVE);
        dialogs.saveAnswer = dir.resolve("before-close.json");
        run(() -> frame.runAfterUnsavedCheck(() -> ran[0] = true));
        waitUntil(() -> ran[0], "action after saving");
        assertTrue(Files.exists(dialogs.saveAnswer));
        assertFalse(onEdt(() -> frame.getSession().isDirty()));
    }

    @Test
    void g10_computerPlayersTakeTheirTurnsAutomatically() throws Exception {
        GameState s = preparedState();
        run(() -> frame.openState(s, new Random(1), null));
        int turn = onEdt(s::getTurnNumber);
        run(() -> frame.getTable().endTurnButton.doClick());
        waitUntil(() -> s.isGameOver() || (s.getActivePlayer().isHuman() && s.getTurnNumber() == turn + 4),
                "three computer turns");
        assertTrue(s.isGameOver() || s.getPhase() == TurnPhase.PRODUCTION);
        assertTrue(onEdt(() -> frame.getSession().getState().getLog().stream()
                .anyMatch(l -> l.startsWith("Production: Bora"))));
    }

    @Test
    void g11_hotSeatHidesTheHandUntilTheNextHumanConfirms() throws Exception {
        GameSetup setup = new GameSetup(List.of(new PlayerSpec("Onur", PlayerKind.HUMAN),
                new PlayerSpec("Çağrı", PlayerKind.HUMAN), new PlayerSpec("Bot", PlayerKind.COMPUTER)),
                MetropolisSide.A, true, 5L);
        GameState s = GameFactory.newGame(setup, new Random(5));
        s.setActiveIndex(0);
        run(() -> frame.openState(s, new Random(1), null));
        assertTrue(onEdt(frame::isHandoverPending));
        assertFalse(onEdt(() -> frame.getTable().produceButton.isEnabled()), "no actions before the handover");
        run(() -> frame.getTable().revealButton.doClick());
        assertFalse(onEdt(frame::isHandoverPending));
        run(() -> frame.getTable().produceButton.doClick());
        run(() -> frame.getTable().endTurnButton.doClick());
        assertEquals("Çağrı", onEdt(() -> s.getActivePlayer().getName()));
        assertTrue(onEdt(frame::isHandoverPending), "hand hidden for the next human");
    }

    @Test
    void g12_setupFormValidatesNamesAndNumbers() throws Exception {
        SetupDialog d = onEdt(() -> new SetupDialog(frame));
        run(() -> {
            d.names[1].setText("  ");
            d.names[2].setText("player 1");
            d.seedField.setText("12x");
        });
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> onEdt(d::readSetup));
        assertTrue(e.getMessage().contains("random seed must be a whole number"));
        assertTrue(e.getMessage().contains("Player 2: Player name must not be empty."));
        assertTrue(e.getMessage().contains("already used"));
        run(() -> {
            d.names[1].setText("Çağrı");
            d.names[2].setText("Bot");
            d.seedField.setText("2026");
            d.playerCount.setSelectedItem(3);
            d.sideB.setSelected(true);
        });
        GameSetup ok = onEdt(d::readSetup);
        assertEquals(3, ok.players().size());
        assertEquals(2026L, ok.seed());
        assertEquals(MetropolisSide.B, ok.metropolisSide());
        run(d::dispose);
    }

    @Test
    void g13_buildDialogPreviewsLegalityIncludingTheRoadExchange() throws Exception {
        GameState s = preparedState();
        String city = TestFixtures.ensureInMarket(s, BuildingType.CITY);
        TestFixtures.give(s, s.getActivePlayer(), ResourceBundle.of(ResourceType.GRAIN, 1, ResourceType.ORE, 3,
                ResourceType.WOOL, 4));
        run(() -> frame.openState(s, new Random(1), null));
        BuildingCard card = s.findInMarket(city).orElseThrow();
        BuildDialog d = onEdt(() -> new BuildDialog(frame, frame.getSession().getEngine(), card));
        assertTrue(onEdt(d::getStatusText).contains("Missing: 1 Grain"));
        assertFalse(onEdt(() -> d.buildButton.isEnabled()));
        run(() -> {
            d.useExchange.setSelected(true);
            d.giveBox.setSelectedItem(ResourceType.WOOL);
            d.receiveBox.setSelectedItem(ResourceType.GRAIN);
            d.updateStatus();
        });
        assertTrue(onEdt(() -> d.buildButton.isEnabled()), onEdt(d::getStatusText));
        BuildRequest req = onEdt(d::currentRequest);
        assertEquals(new ResourceExchange(ResourceType.WOOL, ResourceType.GRAIN), req.exchange());
        run(d::dispose);
        run(() -> frame.performBuild(req));
        assertEquals(2, s.getVictoryPoints(s.getActivePlayer()));
        assertNull(onEdt(() -> frame.getTable().getSelectedCardId()));
    }

    @Test
    void g14_tradeDialogRejectsInvalidOffers() throws Exception {
        GameState s = preparedState();
        TestFixtures.give(s, s.getActivePlayer(), ResourceBundle.of(ResourceType.WOOL, 3));
        run(() -> frame.openState(s, new Random(1), null));
        TradeDialog d = onEdt(() -> new TradeDialog(frame, frame.getSession().getEngine()));
        assertFalse(onEdt(() -> d.offerButton.isEnabled()), "empty offer");
        run(() -> {
            d.givePicker.setValue(ResourceType.WOOL, 2);
            d.receivePicker.setValue(ResourceType.WOOL, 1);
        });
        assertTrue(onEdt(d::getStatusText).contains("both sides"));
        assertFalse(onEdt(() -> d.offerButton.isEnabled()));
        run(() -> {
            d.receivePicker.setValue(ResourceType.WOOL, 0);
            d.receivePicker.setValue(ResourceType.ORE, 1);
        });
        assertTrue(onEdt(() -> d.offerButton.isEnabled()));
        assertNotNull(onEdt(d::currentOffer));
        run(d::dispose);
    }

    @Test
    void g15_resultScreenShowsStandingsAndPlayAgainRestarts() throws Exception {
        GameState s = preparedState();
        Player me = s.getActivePlayer();
        TestFixtures.placeDirect(s, me, BuildingType.CITY);        // 2 VP
        TestFixtures.placeDirect(s, me, BuildingType.SETTLEMENT);  // 3
        TestFixtures.placeDirect(s, me, BuildingType.CITY);        // 4
        TestFixtures.placeDirect(s, me, BuildingType.SETTLEMENT);  // 5
        TestFixtures.placeDirect(s, me, BuildingType.SETTLEMENT);  // 6
        String id = TestFixtures.ensureInMarket(s, BuildingType.SETTLEMENT);
        TestFixtures.give(s, me, BuildingType.SETTLEMENT.getCost());
        run(() -> frame.openState(s, new Random(1), null));
        dialogs.gameOverAnswers.add(UiDialogs.GameOverChoice.PLAY_AGAIN);
        dialogs.saveAnswers.add(UiDialogs.SaveChoice.DISCARD);
        run(() -> frame.performBuild(BuildRequest.of(id)));
        assertTrue(s.isGameOver());
        assertEquals(1, dialogs.results.size());
        String standings = dialogs.results.get(0);
        assertTrue(standings.startsWith(me.getName() + " wins after"), standings);
        assertTrue(standings.contains("1. " + me.getName() + " — 7 VP"), standings);
        assertFalse(onEdt(() -> frame.getTable().endTurnButton.isEnabled()), "no actions after the end");
        waitUntil(() -> frame.getSession().getState() != s, "rematch started");
        GameState rematch = onEdt(() -> frame.getSession().getState());
        assertFalse(rematch.isGameOver());
        assertEquals(s.getPlayers().stream().map(Player::getName).toList(),
                rematch.getPlayers().stream().map(Player::getName).toList(), "same players");
        assertEquals(s.getMetropolisSide(), rematch.getMetropolisSide());
    }
}
