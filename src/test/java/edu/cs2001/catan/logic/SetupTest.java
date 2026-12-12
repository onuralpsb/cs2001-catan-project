package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.TurnPhase;
import edu.cs2001.catan.logic.ai.ComputerTurnPlanner;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SetupTest {

    @Test
    void placementOrderIsForwardThenBackward() throws Exception {
        GameState s = TestFixtures.newGame(4, 1);
        GameEngine e = TestFixtures.engine(s, new ScriptedAgent());
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        List<String> order = new ArrayList<>();
        while (s.getPhase().isSetup()) {
            if (s.getPhase() == TurnPhase.SETUP_SETTLEMENT) {
                order.add(s.getActivePlayer().getName());
            }
            planner.step(e);
        }
        assertEquals(List.of("Ada", "Ben", "Cleo", "Dev", "Dev", "Cleo", "Ben", "Ada"), order);
        assertEquals(TurnPhase.ROLL, s.getPhase());
        assertEquals(1, s.getTurnNumber());
        assertEquals("Ada", s.getActivePlayer().getName());
        for (Player p : s.getPlayers()) {
            assertEquals(2, s.getBoard().count(p, BuildingType.SETTLEMENT));
            assertEquals(2, s.getBoard().count(p, BuildingType.ROAD));
        }
        assertTrue(StateValidator.validate(s).isEmpty(), StateValidator.validate(s).toString());
    }

    @Test
    void distanceRuleAppliesInSetup() throws Exception {
        GameState s = TestFixtures.newGame(3, 1);
        GameEngine e = TestFixtures.engine(s, new ScriptedAgent());
        e.placeSetupSettlement(20);
        int road = s.getBoard().getVertex(20).getEdgeIds().get(0);
        e.placeSetupRoad(road);
        int neighbour = s.getBoard().getVertex(20).getNeighbourIds().get(0);
        GameRuleException ex = assertThrows(GameRuleException.class, () -> e.placeSetupSettlement(neighbour));
        assertTrue(ex.getMessage().contains("Distance rule"));
        assertThrows(GameRuleException.class, () -> e.placeSetupSettlement(20), "occupied");
        assertEquals(1, s.getBoard().getBuildings().size(), "rejected placements change nothing");
    }

    @Test
    void setupRoadMustTouchTheNewSettlement() throws Exception {
        GameState s = TestFixtures.newGame(3, 1);
        GameEngine e = TestFixtures.engine(s, new ScriptedAgent());
        e.placeSetupSettlement(20);
        Board b = s.getBoard();
        int far = -1;
        for (int i = 0; i < Board.EDGE_COUNT; i++) {
            if (!b.getEdge(i).touches(20)) {
                far = i;
                break;
            }
        }
        int farEdge = far;
        GameRuleException ex = assertThrows(GameRuleException.class, () -> e.placeSetupRoad(farEdge));
        assertTrue(ex.getMessage().contains("must touch the settlement"));
        assertEquals(TurnPhase.SETUP_ROAD, s.getPhase());
        assertThrows(GameRuleException.class, () -> e.placeSetupSettlement(40), "a road must come first");
    }

    @Test
    void onlyTheSecondSettlementGivesStartingResources() throws Exception {
        GameState s = TestFixtures.newGame(3, 1);
        GameEngine e = TestFixtures.engine(s, new ScriptedAgent());
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        Player ada = s.getPlayers().get(0);
        planner.step(e);
        assertEquals(0, ada.getHandSize(), "first settlement: no resources");
        while (s.getSetupStep() < 5) {
            planner.step(e);
        }
        assertEquals(ada, s.getActivePlayer(), "Ada places last in the second round");
        e.placeSetupSettlement(e.legalLocations(BuildingType.SETTLEMENT).get(0));
        int vertex = s.getSetupAnchorVertex();
        int productive = 0;
        for (int h : s.getBoard().getVertex(vertex).getHexIds()) {
            HexTile t = s.getBoard().getTile(h);
            if (t.getTerrain().isProductive()) {
                productive++;
            }
        }
        assertEquals(productive, ada.getHandSize());
    }

    @Test
    void normalActionsAreRejectedDuringSetup() {
        GameState s = TestFixtures.newGame(3, 1);
        GameEngine e = TestFixtures.engine(s, new ScriptedAgent());
        assertThrows(GameRuleException.class, e::rollDice);
        assertThrows(GameRuleException.class, () -> e.build(BuildingType.ROAD, 0));
        assertThrows(GameRuleException.class, e::endTurn);
        assertThrows(GameRuleException.class, e::buyDevelopmentCard);
    }
}
