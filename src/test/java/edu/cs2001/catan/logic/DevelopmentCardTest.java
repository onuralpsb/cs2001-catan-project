package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevCardChoice;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TurnPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static edu.cs2001.catan.logic.TestFixtures.edgeBetween;
import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DevelopmentCardTest {

    private GameState s;
    private GameEngine e;
    private Player ada;
    private Player ben;
    private Player cleo;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        e = TestFixtures.engine(s, new ScriptedAgent());
        TestFixtures.startActionPhase(s);
        s.setTurnNumber(4);
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
        cleo = s.getPlayers().get(2);
    }

    /** Gives Ada a card bought in an earlier turn. */
    private DevelopmentCard hold(DevelopmentCardKind kind, int copy) {
        DevelopmentCard c = kind.create(copy);
        ada.addDevelopmentCard(c, 1);
        return c;
    }

    private String playError(DevelopmentCard c, DevCardChoice choice) {
        return assertThrows(GameRuleException.class, () -> e.playDevelopmentCard(c.getId(), choice)).getMessage();
    }

    @Test
    void buyingCostsWoolGrainOreAndTakesTheTopCard() throws Exception {
        assertTrue(assertThrows(GameRuleException.class, e::buyDevelopmentCard).getMessage().contains("You are missing"));
        ada.addResources(GameState.DEVELOPMENT_CARD_COST);
        DevelopmentCard top = s.getDevelopmentDeck().get(0);
        assertEquals(top, e.buyDevelopmentCard());
        assertEquals(24, s.getDevelopmentDeck().size());
        assertEquals(List.of(top), ada.getDevelopmentCards());
        assertTrue(ada.getHand().isEmpty());
        if (top.isPlayable()) {
            assertEquals("A development card cannot be played in the turn it was bought.", playError(top, DevCardChoice.NONE));
        }
    }

    @Test
    void aKnightMovesTheRobberAndCountsForTheArmy() throws Exception {
        DevelopmentCard k = hold(DevelopmentCardKind.KNIGHT, 1);
        e.playDevelopmentCard(k.getId(), null);
        assertEquals(TurnPhase.MOVE_ROBBER, s.getPhase());
        int target = e.legalRobberTiles().get(0);
        e.moveRobber(target, e.robberVictims(target).isEmpty() ? null : e.robberVictims(target).get(0));
        assertEquals(TurnPhase.ACTION, s.getPhase());
        assertEquals(1, ada.getKnightsPlayed());
        assertFalse(ada.getDevelopmentCards().contains(k));
        assertTrue(ada.getPlayedCards().contains(k));
    }

    @Test
    void aKnightBeforeRollingReturnsToTheRoll() throws Exception {
        s.setDice(0, 0);
        s.setPhase(TurnPhase.ROLL);
        DevelopmentCard k = hold(DevelopmentCardKind.KNIGHT, 2);
        e.playDevelopmentCard(k.getId(), null);
        e.moveRobber(e.legalRobberTiles().get(0), null);
        assertEquals(TurnPhase.ROLL, s.getPhase());
    }

    @Test
    void onlyOneCardPerTurn() throws Exception {
        DevelopmentCard k = hold(DevelopmentCardKind.KNIGHT, 3);
        DevelopmentCard m = hold(DevelopmentCardKind.MONOPOLY, 1);
        e.playDevelopmentCard(k.getId(), null);
        e.moveRobber(e.legalRobberTiles().get(0), null);
        assertEquals("You have already played a development card this turn.", playError(m, DevCardChoice.of(ResourceType.ORE)));
    }

    @Test
    void monopolyTakesEveryCardOfOneResource() throws Exception {
        ben.addResources(ResourceBundle.of(ResourceType.GRAIN, 3, ResourceType.ORE, 1));
        cleo.addResources(ResourceBundle.of(ResourceType.GRAIN, 2));
        DevelopmentCard m = hold(DevelopmentCardKind.MONOPOLY, 2);
        assertEquals("Choose the resource for Monopoly.", playError(m, DevCardChoice.NONE));
        e.playDevelopmentCard(m.getId(), DevCardChoice.of(ResourceType.GRAIN));
        assertEquals(5, ada.getCount(ResourceType.GRAIN));
        assertEquals(ResourceBundle.of(ResourceType.ORE, 1), ben.getHand());
        assertTrue(cleo.getHand().isEmpty());
    }

    @Test
    void windfallTakesTwoCardsFromTheBank() throws Exception {
        DevelopmentCard w = hold(DevelopmentCardKind.WINDFALL, 1);
        cleo.addResources(ResourceBundle.of(ResourceType.ORE, ResourceType.BANK_COPIES));
        assertTrue(playError(w, DevCardChoice.of(ResourceType.ORE, ResourceType.WOOL)).contains("The bank does not have"));
        e.playDevelopmentCard(w.getId(), DevCardChoice.of(ResourceType.WOOL, ResourceType.WOOL));
        assertEquals(ResourceBundle.of(ResourceType.WOOL, 2), ada.getHand());
    }

    @Test
    void roadBuildersGivesTwoFreeRoadsForThisTurnOnly() throws Exception {
        var b = s.getBoard();
        List<Integer> p = TestFixtures.path(b, 20, 4);
        put(s, ada, BuildingType.SETTLEMENT, p.get(0));
        put(s, ada, BuildingType.ROAD, edgeBetween(b, p.get(0), p.get(1)));
        DevelopmentCard r = hold(DevelopmentCardKind.ROAD_BUILDERS, 1);
        e.playDevelopmentCard(r.getId(), null);
        assertEquals(2, s.getFreeRoads());
        e.build(BuildingType.ROAD, edgeBetween(b, p.get(1), p.get(2)));
        e.build(BuildingType.ROAD, edgeBetween(b, p.get(2), p.get(3)));
        assertEquals(0, s.getFreeRoads());
        assertEquals(3, b.getRoadsOf(ada).size());
        assertThrows(GameRuleException.class, () -> e.build(BuildingType.ROAD, edgeBetween(b, p.get(3), p.get(4))));
    }

    @Test
    void victoryPointCardsAreHiddenAndNeverPlayed() {
        DevelopmentCard vp = hold(DevelopmentCardKind.VICTORY_POINT, 1);
        assertTrue(playError(vp, DevCardChoice.NONE).contains("never played"));
        assertEquals(0, s.getPublicVictoryPoints(ada));
        assertEquals(1, s.getTotalVictoryPoints(ada));
        assertEquals("Town Hall", vp.getName());
    }

    @Test
    void theFlagResetsForTheNextPlayer() throws Exception {
        DevelopmentCard k = hold(DevelopmentCardKind.KNIGHT, 4);
        e.playDevelopmentCard(k.getId(), null);
        e.moveRobber(e.legalRobberTiles().get(0), null);
        e.endTurn();
        assertFalse(s.isDevelopmentCardPlayed());
        assertEquals(ben, s.getActivePlayer());
        assertEquals("You do not have that development card.",
                assertThrows(GameRuleException.class, () -> e.playDevelopmentCard("KN-05", null)).getMessage());
    }
}
