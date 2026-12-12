package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.Edge;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Harbor;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TradeOffer;
import edu.cs2001.catan.model.TurnPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradeTest {

    private GameState s;
    private GameEngine e;
    private ScriptedAgent agent;
    private Player ada;
    private Player ben;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        agent = new ScriptedAgent();
        e = TestFixtures.engine(s, agent);
        TestFixtures.startActionPhase(s);
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
        ada.addResources(ResourceBundle.of(ResourceType.BRICK, 4, ResourceType.WOOD, 1));
        ben.addResources(ResourceBundle.of(ResourceType.ORE, 2));
    }

    private TradeOffer offer(ResourceBundle give, ResourceBundle receive) {
        return new TradeOffer(ada, ben, give, receive);
    }

    @Test
    void anAcceptedTradeSwapsTheCards() throws Exception {
        agent.acceptTrades = true;
        assertTrue(e.proposeTrade(offer(ResourceBundle.of(ResourceType.BRICK, 2), ResourceBundle.of(ResourceType.ORE, 1))));
        assertEquals(ResourceBundle.of(ResourceType.BRICK, 2, ResourceType.WOOD, 1, ResourceType.ORE, 1), ada.getHand());
        assertEquals(ResourceBundle.of(ResourceType.BRICK, 2, ResourceType.ORE, 1), ben.getHand());
    }

    @Test
    void aDeclinedTradeChangesNothing() throws Exception {
        assertFalse(e.proposeTrade(offer(ResourceBundle.of(ResourceType.BRICK, 1), ResourceBundle.of(ResourceType.ORE, 1))));
        assertEquals(5, ada.getHandSize());
        assertEquals(2, ben.getHandSize());
    }

    @Test
    void invalidOffersAreRejectedBeforeThePartnerIsAsked() {
        ResourceBundle none = ResourceBundle.builder().build();
        assertEquals("Both sides of a trade must contain at least one card.",
                assertThrows(GameRuleException.class, () -> e.proposeTrade(offer(none, ResourceBundle.of(ResourceType.ORE, 1)))).getMessage());
        assertEquals("The same resource cannot be on both sides of a trade.",
                assertThrows(GameRuleException.class, () -> e.proposeTrade(offer(ResourceBundle.of(ResourceType.BRICK, 1),
                        ResourceBundle.of(ResourceType.BRICK, 1, ResourceType.ORE, 1)))).getMessage());
        assertTrue(assertThrows(GameRuleException.class, () -> e.proposeTrade(offer(ResourceBundle.of(ResourceType.WOOL, 1),
                ResourceBundle.of(ResourceType.ORE, 1)))).getMessage().startsWith("You do not have"));
        assertTrue(assertThrows(GameRuleException.class, () -> e.proposeTrade(offer(ResourceBundle.of(ResourceType.BRICK, 1),
                ResourceBundle.of(ResourceType.ORE, 3)))).getMessage().startsWith("Ben does not have"));
        assertTrue(agent.calls.isEmpty());
    }

    @Test
    void theBankTradesFourForOne() throws Exception {
        assertEquals(4, e.bankRate(ResourceType.BRICK));
        e.bankTrade(ResourceType.BRICK, ResourceType.GRAIN);
        assertEquals(ResourceBundle.of(ResourceType.WOOD, 1, ResourceType.GRAIN, 1), ada.getHand());
        assertTrue(assertThrows(GameRuleException.class, () -> e.bankTrade(ResourceType.WOOD, ResourceType.ORE))
                .getMessage().startsWith("You need 4 Wood"));
    }

    @Test
    void harborsImproveTheRate() {
        Harbor generic = s.getBoard().getHarbors().stream().filter(Harbor::isGeneric).findFirst().orElseThrow();
        Harbor brick = s.getBoard().getHarbors().stream().filter(h -> h.resource() == ResourceType.BRICK).findFirst().orElseThrow();
        Edge ge = s.getBoard().getEdge(generic.edgeId());
        TestFixtures.put(s, ada, BuildingType.SETTLEMENT, ge.getVertexA());
        assertEquals(3, e.bankRate(ResourceType.WOOD));
        assertEquals(3, e.bankRate(ResourceType.BRICK));
        TestFixtures.put(s, ada, BuildingType.SETTLEMENT, s.getBoard().getEdge(brick.edgeId()).getVertexB());
        assertEquals(2, e.bankRate(ResourceType.BRICK));
        assertEquals(3, e.bankRate(ResourceType.ORE));
    }

    @Test
    void tradingWaitsForTheRollAndTheBankMustHaveTheCard() {
        s.getPlayers().get(2).addResources(ResourceBundle.of(ResourceType.GRAIN, ResourceType.BANK_COPIES));
        assertEquals("The bank has no Grain left.",
                assertThrows(GameRuleException.class, () -> e.bankTrade(ResourceType.BRICK, ResourceType.GRAIN)).getMessage());
        s.setPhase(TurnPhase.ROLL);
        s.setDice(0, 0);
        assertEquals("Roll the dice before trading.",
                assertThrows(GameRuleException.class, () -> e.bankTrade(ResourceType.BRICK, ResourceType.ORE)).getMessage());
    }
}
