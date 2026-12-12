package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.logic.powers.ArmyTiebreakPower;
import edu.cs2001.hearthland.logic.powers.RoadTiebreakPower;
import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AwardTest {

    @Test
    void longestRoadNeedsThreeRoadsAndMovesOnlyForMore() throws GameRuleException {
        GameState s = TestFixtures.newState(3, MetropolisSide.A, 30);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        GameEngine e = TestFixtures.engine(s);
        Player a = s.getPlayers().get(0);
        Player b = s.getPlayers().get(1);
        TestFixtures.placeDirect(s, a, BuildingType.ROAD);
        e.updateAwards();
        assertEquals(Optional.empty(), s.getAwardHolder(Award.LONGEST_ROAD), "2 roads are not enough");
        String road = TestFixtures.ensureInMarket(s, BuildingType.ROAD);
        TestFixtures.give(s, a, BuildingType.ROAD.getCost());
        e.build(BuildRequest.of(road));
        assertEquals(Optional.of(a), s.getAwardHolder(Award.LONGEST_ROAD));
        assertEquals(1 + 2, s.getVictoryPoints(a));
        TestFixtures.placeDirect(s, b, BuildingType.ROAD);
        TestFixtures.placeDirect(s, b, BuildingType.ROAD);
        e.updateAwards();
        assertEquals(Optional.of(a), s.getAwardHolder(Award.LONGEST_ROAD), "a tie does not take the card");
        TestFixtures.placeDirect(s, b, BuildingType.ROAD);
        e.updateAwards();
        assertEquals(Optional.of(b), s.getAwardHolder(Award.LONGEST_ROAD), "strictly more takes the card");
        assertEquals(1, s.getVictoryPoints(a));
    }

    @Test
    void largestArmyNeedsTwoKnights() {
        GameState s = TestFixtures.newState(4, MetropolisSide.A, 31);
        GameEngine e = TestFixtures.engine(s);
        Player c = s.getPlayers().get(2);
        TestFixtures.placeDirect(s, c, BuildingType.KNIGHT);
        e.updateAwards();
        assertEquals(Optional.empty(), s.getAwardHolder(Award.LARGEST_ARMY));
        TestFixtures.placeDirect(s, c, BuildingType.KNIGHT);
        e.updateAwards();
        assertEquals(Optional.of(c), s.getAwardHolder(Award.LARGEST_ARMY));
        assertEquals(9, c.getHandLimit(), "7 + 2 knights");
    }

    @Test
    void sideBTiebreakMetropolisesWinTies() throws GameRuleException {
        GameState s = TestFixtures.newState(3, MetropolisSide.B, 32);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        GameEngine e = TestFixtures.engine(s);
        Player a = s.getPlayers().get(0);
        Player b = s.getPlayers().get(1);
        for (int i = 0; i < 2; i++) {
            TestFixtures.placeDirect(s, b, BuildingType.ROAD);
            TestFixtures.placeDirect(s, b, BuildingType.KNIGHT);
            TestFixtures.placeDirect(s, a, BuildingType.ROAD);
            TestFixtures.placeDirect(s, a, BuildingType.KNIGHT);
        }
        s.setAwardHolder(Award.LONGEST_ROAD, b);
        s.setAwardHolder(Award.LARGEST_ARMY, b);
        e.updateAwards();
        assertEquals(Optional.of(b), s.getAwardHolder(Award.LONGEST_ROAD), "tie: holder keeps it");
        TestFixtures.placeDirect(s, a, BuildingType.CITY);
        Metropolis toll = s.getMetropolisSupply().stream().filter(m -> m.getPower() instanceof RoadTiebreakPower)
                .findFirst().orElseThrow();
        TestFixtures.give(s, a, ResourceBundle.of(edu.cs2001.hearthland.model.ResourceType.WOOL, 3,
                edu.cs2001.hearthland.model.ResourceType.ORE, 1));
        e.build(BuildRequest.of(toll.getId()));
        assertEquals(Optional.of(a), s.getAwardHolder(Award.LONGEST_ROAD), "Toll Gate wins the tie");
        assertEquals(Optional.of(b), s.getAwardHolder(Award.LARGEST_ARMY), "Toll Gate does not affect the army");
        assertTrue(AwardResolver.hasTiebreak(a, Award.LONGEST_ROAD));
        assertTrue(!AwardResolver.hasTiebreak(a, Award.LARGEST_ARMY));
        assertTrue(new ArmyTiebreakPower().getTiebreakAward().isPresent());
    }
}
