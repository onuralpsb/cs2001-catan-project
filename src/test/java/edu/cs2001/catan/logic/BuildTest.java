package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.City;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.TurnPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static edu.cs2001.catan.logic.TestFixtures.edgeBetween;
import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildTest {

    private GameState s;
    private GameEngine e;
    private Board b;
    private Player ada;
    private Player ben;
    private List<Integer> p;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        e = TestFixtures.engine(s, new ScriptedAgent());
        TestFixtures.startActionPhase(s);
        b = s.getBoard();
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
        p = TestFixtures.path(b, 20, 4);
        put(s, ada, BuildingType.SETTLEMENT, p.get(0));
        put(s, ada, BuildingType.ROAD, edgeBetween(b, p.get(0), p.get(1)));
    }

    private String error(BuildingType type, int location) {
        return assertThrows(GameRuleException.class, () -> e.build(type, location)).getMessage();
    }

    @Test
    void roadsAndSettlementsCostTheirResourcesAndFollowTheDistanceRule() throws Exception {
        TestFixtures.give(ada, TestFixtures.all(3));
        assertTrue(error(BuildingType.SETTLEMENT, p.get(1)).startsWith("Distance rule"));
        e.build(BuildingType.ROAD, edgeBetween(b, p.get(1), p.get(2)));
        e.build(BuildingType.SETTLEMENT, p.get(2));
        // 3 of each, minus a road (brick, wood) and a settlement (brick, wood, wool, grain)
        assertEquals(ResourceBundle.of(edu.cs2001.catan.model.ResourceType.BRICK, 1,
                edu.cs2001.catan.model.ResourceType.WOOD, 1,
                edu.cs2001.catan.model.ResourceType.WOOL, 2,
                edu.cs2001.catan.model.ResourceType.GRAIN, 2,
                edu.cs2001.catan.model.ResourceType.ORE, 3), ada.getHand());
        assertEquals(2, b.count(ada, BuildingType.SETTLEMENT));
        assertEquals(2, s.getPublicVictoryPoints(ada));
    }

    @Test
    void piecesMustConnectToTheOwnNetwork() {
        TestFixtures.give(ada, TestFixtures.all(3));
        int far = TestFixtures.path(b, 45, 1).get(1);
        assertEquals("A settlement must touch one of your roads.", error(BuildingType.SETTLEMENT, 45));
        assertEquals("A road must connect to one of your roads, settlements or cities.",
                error(BuildingType.ROAD, edgeBetween(b, 45, far)));
        assertEquals("There is already a road on this path.", error(BuildingType.ROAD, edgeBetween(b, p.get(0), p.get(1))));
    }

    @Test
    void anOpponentSettlementBlocksARoadThroughIt() {
        TestFixtures.give(ada, TestFixtures.all(3));
        put(s, ben, BuildingType.SETTLEMENT, p.get(1));
        assertEquals("A road must connect to one of your roads, settlements or cities.",
                error(BuildingType.ROAD, edgeBetween(b, p.get(1), p.get(2))));
    }

    @Test
    void aCityReplacesOwnSettlementAndProducesTwo() throws Exception {
        TestFixtures.give(ada, ResourceBundle.of(edu.cs2001.catan.model.ResourceType.GRAIN, 2,
                edu.cs2001.catan.model.ResourceType.ORE, 3));
        put(s, ben, BuildingType.SETTLEMENT, p.get(3));
        assertEquals("A city must replace one of your own settlements.", error(BuildingType.CITY, p.get(3)));
        e.build(BuildingType.CITY, p.get(0));
        assertInstanceOf(City.class, b.getBuildingAt(p.get(0)).orElseThrow());
        assertEquals(0, b.count(ada, BuildingType.SETTLEMENT), "the settlement piece goes back to the supply");
        assertEquals(1, b.count(ada, BuildingType.CITY));
        assertEquals(2, s.getPublicVictoryPoints(ada));
        assertTrue(ada.getHand().isEmpty());
    }

    @Test
    void missingResourcesAreNamedAndNothingChanges() {
        TestFixtures.give(ada, ResourceBundle.of(edu.cs2001.catan.model.ResourceType.BRICK, 1));
        String msg = error(BuildingType.ROAD, edgeBetween(b, p.get(1), p.get(2)));
        assertTrue(msg.contains("You are missing 1 Wood"), msg);
        assertEquals(1, ada.getHandSize());
        assertEquals(1, b.getRoadsOf(ada).size());
    }

    @Test
    void pieceLimitsAreEnforced() {
        TestFixtures.give(ada, TestFixtures.all(5));
        int[] spots = {0, 2, 4, 6};
        for (int v : spots) {
            put(s, ada, BuildingType.SETTLEMENT, v);
        }
        assertEquals(0, e.piecesLeft(ada, BuildingType.SETTLEMENT));
        assertEquals("You have no settlement pieces left.", error(BuildingType.SETTLEMENT, p.get(2)));
    }

    @Test
    void buildingWaitsForTheRollAndLegalLocationsAreReallyLegal() throws Exception {
        s.setPhase(TurnPhase.ROLL);
        s.setDice(0, 0);
        assertEquals("Roll the dice before building.", error(BuildingType.ROAD, edgeBetween(b, p.get(1), p.get(2))));
        s.setDice(3, 4);
        s.setPhase(TurnPhase.ACTION);
        TestFixtures.give(ada, TestFixtures.all(5));
        for (BuildingType type : BuildingType.values()) {
            for (int loc : e.legalLocations(type)) {
                e.checkBuild(type, loc);
            }
        }
        assertTrue(e.legalLocations(BuildingType.CITY).contains(p.get(0)));
        assertEquals(List.of(), e.legalLocations(BuildingType.SETTLEMENT), "no road reaches a free site yet");
    }
}
