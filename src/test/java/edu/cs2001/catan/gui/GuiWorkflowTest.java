package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.logic.GameFactory;
import edu.cs2001.catan.logic.GameSetup;
import edu.cs2001.catan.logic.MapLayout;
import edu.cs2001.catan.logic.PlayerSpec;
import edu.cs2001.catan.logic.TestFixtures;
import edu.cs2001.catan.logic.ai.ComputerAgent;
import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerKind;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TradeOffer;
import edu.cs2001.catan.model.TurnPhase;
import edu.cs2001.catan.persistence.GameFileStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;

import static edu.cs2001.catan.logic.TestFixtures.edgeBetween;
import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Automated GUI workflow tests. They drive the real Swing components (buttons, board clicks,
 * dialogs, the JTable) on the event-dispatch thread; only the standard message and file dialogs
 * are replaced by {@link ScriptedUiDialogs}. Skipped automatically in a headless environment.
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
            f.setBotDelayMs(50); // must outlast one refresh, otherwise the Swing timer can drop an event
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
        long end = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < end) {
            if (onEdt(condition)) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out waiting for: " + what);
    }

    private static GameSetup setup(int humans) {
        List<PlayerSpec> specs = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            specs.add(new PlayerSpec(TestFixtures.NAMES.get(i), i < humans ? PlayerKind.HUMAN : PlayerKind.COMPUTER));
        }
        return new GameSetup(specs, MapLayout.STANDARD, 99L);
    }

    /** Path from vertex 20 used by the prepared positions: Ada owns a settlement at p0 and the road p0-p1. */
    private List<Integer> p;

    /** Ada (human) active in the trade-and-build phase with a settlement, a road and an empty hand. */
    private GameState prepared(int humans) {
        GameState s = GameFactory.newGame(setup(humans), new Random(99));
        TestFixtures.startActionPhase(s);
        Board b = s.getBoard();
        p = TestFixtures.path(b, 20, 4);
        Player ada = s.getPlayers().get(0);
        put(s, ada, BuildingType.SETTLEMENT, p.get(0));
        put(s, ada, BuildingType.ROAD, edgeBetween(b, p.get(0), p.get(1)));
        return s;
    }

    /** A game in progress (setup done by the computer planner) at the start of Ada's turn. */
    private static GameState atHumanRoll() {
        GameState s = TestFixtures.midGame(4, 31L, 60);
        GameEngine e = new GameEngine(s, new Random(31), pl -> new ComputerAgent());
        edu.cs2001.catan.logic.ai.ComputerTurnPlanner planner = new edu.cs2001.catan.logic.ai.ComputerTurnPlanner();
        try {
            while (s.getPhase().isSetup() || !s.getActivePlayer().isHuman() || s.getPhase() != TurnPhase.ROLL) {
                planner.step(e);
            }
        } catch (edu.cs2001.catan.model.GameRuleException ex) {
            throw new AssertionError(ex);
        }
        return s;
    }

    private void open(GameState s) throws Exception {
        run(() -> frame.openState(s, new Random(5), null));
    }

    private GameState state() throws Exception {
        return onEdt(() -> frame.getSession().getState());
    }

    @Test
    void g01_newGameStartsWithTheFirstSetupSettlement() throws Exception {
        run(() -> frame.startNewGame(setup(1)));
        assertEquals(TurnPhase.SETUP_SETTLEMENT, state().getPhase());
        assertEquals(BoardPanel.Mode.SETTLEMENT, onEdt(() -> frame.getBoard().getMode()));
        assertEquals(Board.VERTEX_COUNT, onEdt(() -> frame.getBoard().getTargets().size()), "every intersection is free");
        assertFalse(onEdt(() -> frame.getControls().rollButton.isEnabled()));
        assertTrue(onEdt(frame::getStatusText).contains("Ada places first"));
        assertTrue(onEdt(frame::getTitle).endsWith("unsaved game *"));
    }

    @Test
    void g02_setupRoundsAreCompletedByClickingTheBoard() throws Exception {
        run(() -> frame.startNewGame(setup(1)));
        for (int round = 0; round < 2; round++) {
            waitUntil(() -> frame.getSession().getState().getPhase() == TurnPhase.SETUP_SETTLEMENT
                    && frame.getSession().getState().getActivePlayer().isHuman(), "Ada's setup turn " + (round + 1));
            int vertex = onEdt(() -> frame.getBoard().getTargets().stream().sorted().findFirst().orElseThrow());
            run(() -> frame.getBoard().clickTarget(vertex));
            assertEquals(BoardPanel.Mode.ROAD, onEdt(() -> frame.getBoard().getMode()));
            for (int edge : onEdt(() -> frame.getBoard().getTargets())) {
                assertTrue(state().getBoard().getEdge(edge).touches(vertex), "the setup road must touch the new settlement");
            }
            int edge = onEdt(() -> frame.getBoard().getTargets().iterator().next());
            run(() -> frame.getBoard().clickTarget(edge));
        }
        waitUntil(() -> frame.getSession().getState().getPhase() == TurnPhase.ROLL, "the first turn");
        GameState s = state();
        for (Player pl : s.getPlayers()) {
            assertEquals(2, s.getBoard().count(pl, BuildingType.SETTLEMENT), pl.getName());
            assertEquals(2, s.getBoard().count(pl, BuildingType.ROAD), pl.getName());
        }
        assertEquals("Ada", s.getActivePlayer().getName());
        assertTrue(onEdt(() -> frame.getControls().rollButton.isEnabled()));
    }

    @Test
    void g03_rollButtonRollsOnceAndEnablesBuilding() throws Exception {
        GameState s = prepared(1);
        s.setDice(0, 0);
        s.setPhase(TurnPhase.ROLL);
        open(s);
        assertFalse(onEdt(() -> frame.getControls().endTurnButton.isEnabled()), "roll first");
        run(() -> frame.getControls().rollButton.doClick());
        assertTrue(s.getRollTotal() >= 2 && s.getRollTotal() <= 12);
        assertTrue(onEdt(frame::getStatusText).startsWith("You rolled " + s.getRollTotal()));
        assertFalse(onEdt(() -> frame.getControls().rollButton.isEnabled()));
        if (s.getPhase() == TurnPhase.MOVE_ROBBER) {
            assertEquals(BoardPanel.Mode.ROBBER, onEdt(() -> frame.getBoard().getMode()));
        } else {
            assertTrue(onEdt(() -> frame.getControls().endTurnButton.isEnabled()));
        }
    }

    @Test
    void g04_buildARoadWithTheButtonAndABoardClick() throws Exception {
        GameState s = prepared(1);
        Player ada = s.getPlayers().get(0);
        ada.addResources(ResourceBundle.of(ResourceType.BRICK, 1, ResourceType.WOOD, 1));
        open(s);
        run(() -> frame.getControls().roadButton.doClick());
        assertEquals(BuildingType.ROAD, onEdt(frame::getPlacing));
        assertEquals(BoardPanel.Mode.ROAD, onEdt(() -> frame.getBoard().getMode()));
        int target = edgeBetween(s.getBoard(), p.get(1), p.get(2));
        assertTrue(onEdt(() -> frame.getBoard().getTargets().contains(target)));
        run(() -> frame.getBoard().clickTarget(target));
        assertTrue(s.getBoard().getRoadAt(target).isPresent());
        assertTrue(ada.getHand().isEmpty(), "the road was paid for");
        assertNull(onEdt(frame::getPlacing));
        assertEquals(BoardPanel.Mode.NONE, onEdt(() -> frame.getBoard().getMode()));
    }

    @Test
    void g05_unaffordableBuildShowsTheReasonAndCancelWorks() throws Exception {
        GameState s = prepared(1);
        open(s);
        run(() -> frame.getControls().settlementButton.doClick());
        assertEquals(1, dialogs.errors.size());
        assertTrue(dialogs.errors.get(0).startsWith("Cannot build a settlement: A settlement costs"), dialogs.errors.get(0));
        assertNull(onEdt(frame::getPlacing));
        s.getPlayers().get(0).addResources(TestFixtures.all(1));
        run(() -> frame.getControls().roadButton.doClick());
        assertTrue(onEdt(() -> frame.getControls().cancelButton.isVisible()));
        run(() -> frame.getControls().cancelButton.doClick());
        assertNull(onEdt(frame::getPlacing));
        assertEquals(5, s.getPlayers().get(0).getHandSize(), "nothing was paid");
    }

    @Test
    void g06_clicksOutsideTheHighlightedTargetsAreIgnored() throws Exception {
        GameState s = prepared(1);
        s.getPlayers().get(0).addResources(TestFixtures.all(2));
        open(s);
        run(() -> frame.getControls().roadButton.doClick());
        int illegal = edgeBetween(s.getBoard(), p.get(2), p.get(3));
        assertFalse(onEdt(() -> frame.getBoard().getTargets().contains(illegal)));
        run(() -> frame.getBoard().clickTarget(illegal));
        assertTrue(s.getBoard().getRoadAt(illegal).isEmpty());
        assertEquals(BuildingType.ROAD, onEdt(frame::getPlacing), "still placing");
    }

    @Test
    void g07_robberTileClickAsksWhomToRob() throws Exception {
        GameState s = prepared(1);
        HexTile six = TestFixtures.innerTile(s.getBoard(), 6);
        Player ben = s.getPlayers().get(1);
        Player cleo = s.getPlayers().get(2);
        put(s, ben, BuildingType.SETTLEMENT, six.getVertexIds().get(0));
        put(s, cleo, BuildingType.SETTLEMENT, six.getVertexIds().get(3));
        ben.addResources(ResourceBundle.of(ResourceType.ORE, 1));
        cleo.addResources(ResourceBundle.of(ResourceType.WOOL, 2));
        s.setPhaseAfterRobber(TurnPhase.ACTION);
        s.setPhase(TurnPhase.MOVE_ROBBER);
        open(s);
        assertEquals(BoardPanel.Mode.ROBBER, onEdt(() -> frame.getBoard().getMode()));
        dialogs.chooseAnswers.add("Cleo (2 cards)");
        run(() -> frame.getBoard().clickTarget(six.getId()));
        assertEquals(1, dialogs.chooseQuestions.size());
        assertEquals(six.getId(), s.getBoard().getRobberHexId());
        assertEquals(1, cleo.getHandSize());
        assertEquals(1, ben.getHandSize());
        assertEquals(ResourceBundle.of(ResourceType.WOOL, 1), s.getPlayers().get(0).getHand());
        assertEquals(TurnPhase.ACTION, s.getPhase());
    }

    @Test
    void g08_tradeDialogOnlyEnablesValidOffers() throws Exception {
        GameState s = prepared(1);
        Player ada = s.getPlayers().get(0);
        Player ben = s.getPlayers().get(1);
        ada.addResources(ResourceBundle.of(ResourceType.BRICK, 3));
        ben.addResources(ResourceBundle.of(ResourceType.ORE, 1));
        open(s);
        TradeDialog d = onEdt(() -> new TradeDialog(frame, frame.getSession().getEngine()));
        assertFalse(onEdt(d.offerButton::isEnabled), "an empty offer");
        run(() -> {
            d.partner.setSelectedItem(ben);
            d.give.setValue(ResourceType.BRICK, 1);
            d.receive.setValue(ResourceType.ORE, 2);
        });
        assertFalse(onEdt(d.offerButton::isEnabled), "Ben has only one ore");
        assertTrue(onEdt(() -> d.status.getText()).startsWith("<html>Ben does not have"));
        run(() -> d.receive.setValue(ResourceType.ORE, 1));
        assertTrue(onEdt(d.offerButton::isEnabled));
        TradeOffer offer = onEdt(d::currentOffer);
        run(d::dispose);
        run(() -> frame.performTrade(offer));
        // the computer accepts only offers that help it; either way the hands stay consistent
        int total = ada.getHandSize() + ben.getHandSize();
        assertEquals(4, total);
        assertTrue(onEdt(frame::getStatusText).contains("Ben"));
    }

    @Test
    void g09_bankDialogShowsTheRateAndTrades() throws Exception {
        GameState s = prepared(1);
        Player ada = s.getPlayers().get(0);
        ada.addResources(ResourceBundle.of(ResourceType.GRAIN, 4));
        open(s);
        int rate0 = onEdt(() -> frame.getSession().getEngine().bankRate(ResourceType.GRAIN));
        BankTradeDialog d = onEdt(() -> new BankTradeDialog(frame, frame.getSession().getEngine()));
        run(() -> d.give.setSelectedItem(ResourceType.ORE));
        assertFalse(onEdt(d.tradeButton::isEnabled));
        run(() -> {
            d.give.setSelectedItem(ResourceType.GRAIN);
            d.receive.setSelectedItem(ResourceType.ORE);
        });
        assertEquals(Integer.toString(rate0), onEdt(d.rateLabel::getText));
        assertTrue(onEdt(d.tradeButton::isEnabled));
        run(d::dispose);
        run(() -> frame.performBankTrade(ResourceType.GRAIN, ResourceType.ORE));
        assertEquals(ResourceBundle.builder().add(ResourceType.ORE, 1).add(ResourceType.GRAIN, 4 - rate0).build(), ada.getHand());
        assertEquals("Traded " + rate0 + " Grain for 1 Ore.", onEdt(frame::getStatusText));
    }

    @Test
    void g10_developmentCardDialogAndPlayingAKnight() throws Exception {
        GameState s = prepared(1);
        Player ada = s.getPlayers().get(0);
        s.setTurnNumber(3);
        DevelopmentCard fresh = DevelopmentCardKind.MONOPOLY.create(1);
        DevelopmentCard knight = DevelopmentCardKind.KNIGHT.create(1);
        ada.addDevelopmentCard(fresh, 3);
        ada.addDevelopmentCard(knight, 2);
        open(s);
        assertTrue(onEdt(() -> frame.getControls().playCardButton.isEnabled()));
        DevelopmentCardDialog d = onEdt(() -> new DevelopmentCardDialog(frame, frame.getSession().getEngine()));
        run(() -> d.list.setSelectedValue(fresh, false));
        assertFalse(onEdt(d.playButton::isEnabled));
        assertTrue(onEdt(() -> d.status.getText()).contains("bought this card this turn"));
        run(() -> d.list.setSelectedValue(knight, false));
        assertTrue(onEdt(d.playButton::isEnabled));
        run(d::dispose);
        run(() -> frame.performPlay(knight.getId(), null));
        assertEquals(TurnPhase.MOVE_ROBBER, s.getPhase());
        assertEquals(BoardPanel.Mode.ROBBER, onEdt(() -> frame.getBoard().getMode()));
        assertEquals(1, ada.getKnightsPlayed());
    }

    @Test
    void g11_endTurnLetsTheComputersPlayUntilTheHumanIsBack() throws Exception {
        GameState s = prepared(1);
        open(s);
        run(() -> frame.getControls().endTurnButton.doClick());
        waitUntil(() -> frame.getSession().getState().getActivePlayer().isHuman()
                && frame.getSession().getState().getPhase() == TurnPhase.ROLL, "Ada's next turn");
        assertEquals(5, s.getTurnNumber(), "Ben, Cleo and Dev each played one turn");
        assertTrue(s.getLog().stream().anyMatch(l -> l.startsWith("Dev rolls")));
        assertTrue(onEdt(() -> frame.getControls().rollButton.isEnabled()));
    }

    @Test
    void g12_hotSeatHidesTheHandUntilTheNextPlayerConfirms() throws Exception {
        GameState s = prepared(2);
        open(s);
        assertTrue(onEdt(frame::isHandoverPending), "with two humans even the first turn starts hidden");
        run(() -> frame.getControls().revealButton.doClick());
        assertEquals("Ada's hand", onEdt(() -> frame.getControls().handTitle.getText()));
        run(() -> frame.getControls().endTurnButton.doClick());
        assertEquals("Ben", s.getActivePlayer().getName());
        assertTrue(onEdt(frame::isHandoverPending));
        assertTrue(onEdt(() -> frame.getControls().revealButton.isVisible()));
        assertEquals("Hand hidden", onEdt(() -> frame.getControls().handTitle.getText()));
        assertFalse(onEdt(() -> frame.getControls().rollButton.isEnabled()));
        run(() -> frame.getControls().revealButton.doClick());
        assertFalse(onEdt(frame::isHandoverPending));
        assertEquals("Ben's hand", onEdt(() -> frame.getControls().handTitle.getText()));
        assertTrue(onEdt(() -> frame.getControls().rollButton.isEnabled()));
    }

    @Test
    void g13_playersTableFiltersAndShowsDetails() throws Exception {
        GameState s = prepared(2);
        open(s);
        PlayersPanel panel = onEdt(frame::getPlayersPanel);
        assertEquals(4, onEdt(panel.table::getRowCount));
        run(() -> panel.filter.setSelectedIndex(1));
        assertEquals(2, onEdt(panel.table::getRowCount), "two humans");
        run(() -> panel.detailsButton.doClick());
        assertEquals(List.of("No player selected: Select a player in the table first."), dialogs.errors);
        run(() -> {
            panel.table.setRowSelectionInterval(0, 0);
            panel.detailsButton.doClick();
        });
        assertEquals(1, dialogs.infos.size());
        assertTrue(dialogs.infos.get(0).contains("Ada (Human)"), dialogs.infos.get(0));
        assertTrue(dialogs.infos.get(0).contains("Settlements on the board: 1 (4 left)"), dialogs.infos.get(0));
    }

    @Test
    void g14_saveThenLoadAndRejectABrokenFile() throws Exception {
        GameState s = atHumanRoll();
        open(s);
        Path file = dir.resolve("game.json");
        dialogs.saveAnswer = file;
        run(() -> frame.saveAs(null));
        waitUntil(() -> !frame.isBusy(), "saving");
        assertTrue(Files.exists(file));
        assertFalse(onEdt(() -> frame.getSession().isDirty()));
        assertEquals("Catan — game.json", onEdt(frame::getTitle));

        Path broken = Files.writeString(dir.resolve("broken.json"), "{\"format\": \"catan-save\",");
        run(() -> frame.load(broken));
        waitUntil(() -> !frame.isBusy(), "loading the broken file");
        assertEquals(1, dialogs.errors.size());
        assertTrue(dialogs.errors.get(0).startsWith("Could not open saved game: Malformed JSON"), dialogs.errors.get(0));
        assertSame(s, state(), "the running game was not replaced");

        run(() -> frame.load(file));
        waitUntil(() -> !frame.isBusy() && frame.getSession().getState() != s, "loading the saved game");
        assertEquals(TestFixtures.snapshot(s), TestFixtures.snapshot(state()));
    }

    @Test
    void g15_setupDialogExplainsEveryProblem() throws Exception {
        SetupDialog d = onEdt(() -> new SetupDialog(frame));
        run(() -> {
            d.playerCount.setSelectedItem(3);
            d.names[0].setText("Ada");
            d.names[1].setText("ada");
            d.names[2].setText(" ");
            for (int i = 0; i < 3; i++) {
                d.kinds[i].setSelectedItem(PlayerKind.COMPUTER);
            }
            d.seedField.setText("abc");
        });
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> onEdt(d::readSetup));
        String msg = e.getMessage();
        assertTrue(msg.contains("whole number"), msg);
        assertTrue(msg.contains("human"), msg);
        assertEquals(4, msg.split("\n").length, msg);
        run(() -> d.startButton.doClick());
        assertTrue(onEdt(d::getErrorText).contains("whole number"));
        run(() -> {
            d.names[1].setText("Ben");
            d.names[2].setText("Cleo");
            d.kinds[0].setSelectedItem(PlayerKind.HUMAN);
            d.seedField.setText("42");
            d.randomMap.setSelected(true);
        });
        GameSetup ok = onEdt(d::readSetup);
        assertEquals(MapLayout.RANDOM, ok.layout());
        assertEquals(42L, ok.seed());
        run(d::dispose);
    }

    @Test
    void g16_theTenthPointEndsTheGameAndShowsTheStandings() throws Exception {
        GameState s = prepared(1);
        Player ada = s.getPlayers().get(0);
        put(s, ada, BuildingType.CITY, 0);
        put(s, ada, BuildingType.CITY, 2);
        put(s, ada, BuildingType.SETTLEMENT, 4);
        put(s, ada, BuildingType.SETTLEMENT, 6);
        ada.addDevelopmentCard(DevelopmentCardKind.VICTORY_POINT.create(1), 1);
        ada.addDevelopmentCard(DevelopmentCardKind.VICTORY_POINT.create(2), 1);
        assertEquals(9, s.getTotalVictoryPoints(ada));
        ada.addResources(BuildingType.CITY.getCost());
        open(s);
        run(() -> frame.getControls().cityButton.doClick());
        run(() -> frame.getBoard().clickTarget(4));
        assertTrue(s.isGameOver());
        assertEquals(1, dialogs.results.size());
        String standings = dialogs.results.get(0);
        assertTrue(standings.startsWith("Ada wins in turn 1!"), standings);
        assertTrue(standings.contains("1. Ada — 10 VP (incl. 2 from cards)"), standings);
        assertFalse(onEdt(() -> frame.getControls().endTurnButton.isEnabled()));
        run(() -> frame.endTurn());
        assertTrue(dialogs.errors.get(dialogs.errors.size() - 1).startsWith("Game over"));
    }

    @Test
    void g17_engineAndViewStayInStepDuringAComputerOnlyStretch() throws Exception {
        GameState s = prepared(1);
        open(s);
        GameEngine engine = onEdt(() -> frame.getSession().getEngine());
        run(() -> frame.getControls().endTurnButton.doClick());
        waitUntil(() -> frame.getSession().getState().getActivePlayer().isHuman(), "Ada's turn again");
        assertSame(engine, onEdt(() -> frame.getSession().getEngine()));
        assertEquals(4, onEdt(() -> frame.getPlayersPanel().table.getRowCount()));
        assertTrue(onEdt(() -> frame.getSession().isDirty()));
    }
}
