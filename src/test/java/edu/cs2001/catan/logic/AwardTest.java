package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static edu.cs2001.catan.logic.TestFixtures.edgeBetween;
import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AwardTest {

    private GameState s;
    private Board b;
    private Player ada;
    private Player ben;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        TestFixtures.startActionPhase(s);
        b = s.getBoard();
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
    }

    private void roads(Player p, List<Integer> path) {
        for (int i = 0; i + 1 < path.size(); i++) {
            put(s, p, BuildingType.ROAD, edgeBetween(b, path.get(i), path.get(i + 1)));
        }
    }

    private Optional<Player> holder(Award a) {
        AwardResolver.update(s);
        return s.getAwardHolder(a);
    }

    @Test
    void longestRoadNeedsFiveConnectedRoads() {
        List<Integer> p = TestFixtures.path(b, 20, 5);
        roads(ada, p.subList(0, 5));
        assertEquals(4, RoadNetwork.longestRoad(b, ada));
        assertEquals(Optional.empty(), holder(Award.LONGEST_ROAD));
        roads(ada, p.subList(4, 6));
        assertEquals(5, RoadNetwork.longestRoad(b, ada));
        assertEquals(Optional.of(ada), holder(Award.LONGEST_ROAD));
        assertEquals(2, s.getPublicVictoryPoints(ada));
    }

    @Test
    void aLoopAroundATileCountsEveryRoad() {
        HexTile t = b.getTile(9);
        List<Integer> ring = new java.util.ArrayList<>(t.getVertexIds());
        ring.add(ring.get(0));
        roads(ada, ring);
        assertEquals(6, RoadNetwork.longestRoad(b, ada));
    }

    @Test
    void aTieKeepsTheHolderAndALongerRoadTakesIt() {
        roads(ada, TestFixtures.path(b, 20, 5));
        holder(Award.LONGEST_ROAD);
        List<Integer> other = TestFixtures.path(b, 47, 6);
        roads(ben, other.subList(0, 6));
        assertEquals(5, RoadNetwork.longestRoad(b, ben));
        assertEquals(Optional.of(ada), holder(Award.LONGEST_ROAD));
        roads(ben, other.subList(5, 7));
        assertEquals(Optional.of(ben), holder(Award.LONGEST_ROAD));
    }

    @Test
    void anOpponentSettlementBreaksARoad() {
        List<Integer> p = TestFixtures.path(b, 20, 5);
        roads(ada, p);
        holder(Award.LONGEST_ROAD);
        put(s, ben, BuildingType.SETTLEMENT, p.get(2));
        assertEquals(3, RoadNetwork.longestRoad(b, ada));
        assertEquals(Optional.empty(), holder(Award.LONGEST_ROAD));
    }

    @Test
    void largestArmyNeedsThreeKnightsAndTheMostOfThem() {
        for (int i = 1; i <= 2; i++) {
            ada.addPlayedCard(DevelopmentCardKind.KNIGHT.create(i));
        }
        assertEquals(Optional.empty(), holder(Award.LARGEST_ARMY));
        ada.addPlayedCard(DevelopmentCardKind.KNIGHT.create(3));
        assertEquals(Optional.of(ada), holder(Award.LARGEST_ARMY));
        for (int i = 4; i <= 6; i++) {
            ben.addPlayedCard(DevelopmentCardKind.KNIGHT.create(i));
        }
        assertEquals(Optional.of(ada), holder(Award.LARGEST_ARMY), "a tie does not take the award");
        ben.addPlayedCard(DevelopmentCardKind.KNIGHT.create(7));
        assertEquals(Optional.of(ben), holder(Award.LARGEST_ARMY));
        assertEquals(2, s.getPublicVictoryPoints(ben));
    }
}
