package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.TradeOffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static edu.cs2001.hearthland.model.ResourceType.BRICK;
import static edu.cs2001.hearthland.model.ResourceType.ORE;
import static edu.cs2001.hearthland.model.ResourceType.WOOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradeTest {

    private GameState s;
    private ScriptedAgent agent;
    private GameEngine engine;
    private Player me;
    private Player partner;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newState(4, MetropolisSide.A, 50);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        agent = new ScriptedAgent();
        engine = TestFixtures.engine(s, agent);
        me = s.getActivePlayer();
        partner = s.getPlayers().get(2);
        TestFixtures.give(s, me, ResourceBundle.of(WOOL, 3));
        TestFixtures.give(s, partner, ResourceBundle.of(ORE, 2));
    }

    @Test
    void acceptedTradeMovesCardsAndPartnerDrawsOne() throws GameRuleException {
        TradeOffer offer = new TradeOffer(partner.getId(), ResourceBundle.of(WOOL, 3), ResourceBundle.of(ORE, 1));
        assertTrue(engine.proposeTrade(offer));
        assertEquals(ResourceBundle.of(ORE, 1), me.getResources());
        assertEquals(1 + 3 + 1, partner.getHandSize(), "1 ore left + 3 wool + 1 drawn card");
        assertTrue(s.isTradeUsed());
        GameRuleException second = assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer(partner.getId(), ResourceBundle.of(ORE, 1), ResourceBundle.of(WOOL, 1))));
        assertTrue(second.getMessage().contains("only once per turn"));
    }

    @Test
    void declinedTradeDoesNotUseUpTheTurnsTrade() throws GameRuleException {
        agent.acceptTrades = false;
        String before = TestFixtures.snapshot(s);
        assertFalse(engine.proposeTrade(new TradeOffer(partner.getId(), ResourceBundle.of(WOOL, 1), ResourceBundle.of(ORE, 1))));
        assertFalse(s.isTradeUsed());
        String after = TestFixtures.snapshot(s);
        assertEquals(before.replaceAll("(?s)\"log\".*", ""), after.replaceAll("(?s)\"log\".*", ""),
                "only the log changed");
    }

    @Test
    void invalidOffersAreRejected() {
        String before = TestFixtures.snapshot(s);
        assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer(me.getId(), ResourceBundle.of(WOOL, 1), ResourceBundle.of(ORE, 1))), "self");
        assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer(partner.getId(), ResourceBundle.EMPTY, ResourceBundle.of(ORE, 1))), "gift");
        assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer(partner.getId(), ResourceBundle.of(WOOL, 2), ResourceBundle.of(WOOL, 1))), "same type");
        assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer(partner.getId(), ResourceBundle.of(BRICK, 1), ResourceBundle.of(ORE, 1))), "not owned");
        assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer("P9", ResourceBundle.of(WOOL, 1), ResourceBundle.of(ORE, 1))), "unknown partner");
        GameRuleException lacking = assertThrows(GameRuleException.class, () -> engine.proposeTrade(
                new TradeOffer(partner.getId(), ResourceBundle.of(WOOL, 1), ResourceBundle.of(ORE, 3))));
        assertTrue(lacking.getMessage().contains("does not have"));
        assertEquals(before.replaceAll("(?s)\"log\".*", ""), TestFixtures.snapshot(s).replaceAll("(?s)\"log\".*", ""));
        assertTrue(agent.calls.size() == 1, "partner is asked only for valid offers");
    }
}
