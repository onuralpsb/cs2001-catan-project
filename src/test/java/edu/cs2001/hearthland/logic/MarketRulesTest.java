package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketRulesTest {

    @Test
    void fiveIdenticalCardsAreShuffledBack() {
        GameState s = TestFixtures.newState(4, MetropolisSide.A, 60);
        s.getBuildingDeck().addAllToBottom(s.clearMarket());
        List<BuildingCard> roads = new ArrayList<>(s.getBuildingDeck().getCards().stream()
                .filter(c -> c.getType() == BuildingType.ROAD).limit(5).toList());
        roads.forEach(r -> s.getBuildingDeck().removeById(r.getId()));
        roads.forEach(s::addToMarket);
        assertTrue(MarketRules.isFiveIdentical(s.getMarket()));
        List<String> log = new ArrayList<>();
        MarketRules.fixFiveIdentical(s, new Random(1), log::add);
        assertFalse(MarketRules.isFiveIdentical(s.getMarket()));
        assertEquals(5, s.getMarket().size());
        assertEquals(1, log.size());
        assertTrue(StateValidator.validate(s).isEmpty());
    }

    @Test
    void marketShrinksWhenTheBuildingDeckIsUsedUp() {
        GameState s = TestFixtures.newState(4, MetropolisSide.A, 61);
        List<BuildingCard> deck = s.getBuildingDeck().takeAll();
        BuildingCard taken = s.getMarket().get(0);
        s.removeFromMarket(taken);
        MarketRules.refill(s, new Random(1), x -> { });
        assertEquals(4, s.getMarket().size());
        s.getBuildingDeck().addAllToBottom(deck);
        s.getBuildingDeck().addToBottom(taken);
        MarketRules.refill(s, new Random(1), x -> { });
        assertEquals(5, s.getMarket().size());
    }
}
