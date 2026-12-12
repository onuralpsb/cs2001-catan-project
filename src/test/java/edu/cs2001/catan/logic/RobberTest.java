package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TurnPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RobberTest {

    private GameState s;
    private GameEngine e;
    private ScriptedAgent agent;
    private Player ada;
    private Player ben;
    private Player cleo;
    private HexTile six;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        agent = new ScriptedAgent();
        e = TestFixtures.engine(s, agent);
        TestFixtures.startActionPhase(s);
        s.setDice(0, 0);
        s.setPhase(TurnPhase.ROLL);
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
        cleo = s.getPlayers().get(2);
        six = TestFixtures.innerTile(s.getBoard(), 6);
        put(s, ben, BuildingType.SETTLEMENT, six.getVertexIds().get(0));
    }

    @Test
    void aSevenMakesBigHandsDiscardHalfAndProducesNothing() throws Exception {
        ada.addResources(ResourceBundle.of(ResourceType.BRICK, 5, ResourceType.ORE, 4));
        ben.addResources(ResourceBundle.of(ResourceType.WOOL, 8));
        cleo.addResources(ResourceBundle.of(ResourceType.GRAIN, 7));
        assertEquals(7, e.rollDice(3, 4));
        assertEquals(List.of("discard Ada 4", "discard Ben 4"), agent.calls, "7 cards are safe");
        assertEquals(5, ada.getHandSize());
        assertEquals(4, ben.getHandSize());
        assertEquals(7, cleo.getHandSize());
        assertEquals(TurnPhase.MOVE_ROBBER, s.getPhase());
        assertThrows(GameRuleException.class, () -> e.build(BuildingType.ROAD, 0));
        assertThrows(GameRuleException.class, e::endTurn);
    }

    @Test
    void anInvalidDiscardChoiceIsReplacedByAnAutomaticOne() throws Exception {
        ada.addResources(ResourceBundle.of(ResourceType.BRICK, 8));
        agent.discard = ResourceBundle.of(ResourceType.ORE, 4);
        e.rollDice(6, 1);
        assertEquals(4, ada.getCount(ResourceType.BRICK));
        assertTrue(s.getLog().stream().anyMatch(l -> l.contains("chosen automatically")));
    }

    @Test
    void theRobberMovesAndStealsOneCardFromAPlayerOnTheTile() throws Exception {
        ben.addResources(ResourceBundle.of(ResourceType.WOOL, 2));
        e.rollDice(5, 2);
        int start = s.getBoard().getRobberHexId();
        assertFalse(e.legalRobberTiles().contains(start));
        assertEquals(18, e.legalRobberTiles().size());
        assertEquals("The robber must move to a different tile.",
                assertThrows(GameRuleException.class, () -> e.moveRobber(start, null)).getMessage());
        assertEquals(List.of(ben), e.robberVictims(six.getId()));
        assertEquals("Choose a player to steal from.",
                assertThrows(GameRuleException.class, () -> e.moveRobber(six.getId(), null)).getMessage());
        assertThrows(GameRuleException.class, () -> e.moveRobber(six.getId(), cleo));
        e.moveRobber(six.getId(), ben);
        assertEquals(six.getId(), s.getBoard().getRobberHexId());
        assertEquals(1, ada.getCount(ResourceType.WOOL));
        assertEquals(1, ben.getCount(ResourceType.WOOL));
        assertEquals(TurnPhase.ACTION, s.getPhase());
    }

    @Test
    void playersWithoutCardsAndTheActivePlayerAreNotVictims() throws Exception {
        put(s, ada, BuildingType.SETTLEMENT, six.getVertexIds().get(3));
        ada.addResources(ResourceBundle.of(ResourceType.ORE, 1));
        e.rollDice(4, 3);
        assertEquals(List.of(), e.robberVictims(six.getId()));
        e.moveRobber(six.getId(), null);
        assertEquals(1, ada.getHandSize());
        assertEquals(TurnPhase.ACTION, s.getPhase());
    }
}
