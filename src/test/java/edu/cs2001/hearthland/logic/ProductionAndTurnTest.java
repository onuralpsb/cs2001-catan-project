package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.TurnPhase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionAndTurnTest {

    @Test
    void activePlayerDrawsBonusForCitiesAndMetropolisesOthersDrawOne() throws GameRuleException {
        GameState s = TestFixtures.newState(4, MetropolisSide.A, 5);
        s.setActiveIndex(0);
        Player active = s.getPlayers().get(0);
        TestFixtures.placeDirect(s, active, BuildingType.SETTLEMENT);
        TestFixtures.placeDirect(s, active, BuildingType.CITY);       // on the starting settlement
        TestFixtures.placeDirect(s, active, BuildingType.CITY);       // on the second settlement
        TestFixtures.placeDirect(s, active, BuildingType.METROPOLIS); // covers one city
        GameEngine e = TestFixtures.engine(s);
        int before = active.getHandSize();
        int otherBefore = s.getPlayers().get(1).getHandSize();
        e.produceResources();
        assertEquals(before + 1 + 1 + 2, active.getHandSize(), "1 + City 1 + Metropolis(A) 2");
        assertEquals(otherBefore + 1, s.getPlayers().get(1).getHandSize());
        assertEquals(TurnPhase.ACTION, s.getPhase());
    }

    @Test
    void sideBMetropolisGivesOneExtra() throws GameRuleException {
        GameState s = TestFixtures.newState(3, MetropolisSide.B, 5);
        s.setActiveIndex(0);
        Player active = s.getPlayers().get(0);
        TestFixtures.placeDirect(s, active, BuildingType.CITY);
        TestFixtures.placeDirect(s, active, BuildingType.METROPOLIS);
        int before = active.getHandSize();
        TestFixtures.engine(s).produceResources();
        assertEquals(before + 2, active.getHandSize(), "1 + Metropolis(B) 1");
    }

    @Test
    void phaseOrderIsEnforced() throws GameRuleException {
        GameState s = TestFixtures.newState(3, MetropolisSide.A, 6);
        GameEngine e = TestFixtures.engine(s);
        String before = TestFixtures.snapshot(s);
        assertThrows(GameRuleException.class, e::endTurn);
        assertThrows(GameRuleException.class, () -> e.build(BuildRequest.of(s.getMarket().get(0).getId())));
        assertEquals(before, TestFixtures.snapshot(s), "rejected actions change nothing");
        e.produceResources();
        assertThrows(GameRuleException.class, e::produceResources, "only once per turn");
        Player first = s.getActivePlayer();
        e.endTurn();
        assertEquals(s.getPlayers().get((s.getPlayers().indexOf(first) + 1) % 3), s.getActivePlayer(), "clockwise");
        assertEquals(2, s.getTurnNumber());
        assertEquals(TurnPhase.PRODUCTION, s.getPhase());
        assertFalse(s.isTradeUsed());
        assertFalse(s.isExchangeUsed());
    }

    @Test
    void emptyResourceDeckIsRefilledFromTheDiscardPile() throws GameRuleException {
        GameState s = TestFixtures.newState(3, MetropolisSide.A, 8);
        List<ResourceCard> all = s.getResourceDeck().takeAll();
        s.getResourceDiscard().addAllToBottom(all.subList(0, 2));
        // the rest goes to player 3's hand so that only 2 cards can be drawn
        all.subList(2, all.size()).forEach(c -> s.getPlayers().get(2).addToHand(c));
        GameEngine e = TestFixtures.engine(s);
        e.produceResources();
        assertTrue(s.getLog().stream().anyMatch(l -> l.contains("shuffled into a new resource deck")));
        assertTrue(s.getLog().stream().anyMatch(l -> l.contains("No resource cards are left")));
        assertTrue(StateValidator.validate(s).isEmpty(), StateValidator.validate(s).toString());
    }
}
