package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TurnPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VictoryTest {

    private GameState s;
    private GameEngine e;
    private Player ada;
    private Player ben;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        e = TestFixtures.engine(s, new ScriptedAgent());
        TestFixtures.startActionPhase(s);
        s.setTurnNumber(6);
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
        // Ada: 2 cities + 3 settlements = 7 public points, plus 2 hidden victory point cards
        put(s, ada, BuildingType.CITY, 0);
        put(s, ada, BuildingType.CITY, 2);
        put(s, ada, BuildingType.SETTLEMENT, 4);
        put(s, ada, BuildingType.SETTLEMENT, 6);
        put(s, ada, BuildingType.SETTLEMENT, 8);
        ada.addDevelopmentCard(DevelopmentCardKind.VICTORY_POINT.create(1), 1);
        ada.addDevelopmentCard(DevelopmentCardKind.VICTORY_POINT.create(2), 1);
    }

    @Test
    void nineIsNotEnoughAndTheTenthPointWinsAtOnce() throws Exception {
        assertEquals(7, s.getPublicVictoryPoints(ada));
        assertEquals(9, s.getTotalVictoryPoints(ada));
        assertFalse(s.isGameOver());
        ada.addResources(ResourceBundle.of(ResourceType.GRAIN, 2, ResourceType.ORE, 3));
        e.build(BuildingType.CITY, 4);
        assertTrue(s.isGameOver());
        assertEquals(TurnPhase.GAME_OVER, s.getPhase());
        assertEquals(Optional.of(ada), s.getWinner());
        assertThrows(GameRuleException.class, e::endTurn);
        assertThrows(GameRuleException.class, e::buyDevelopmentCard);
    }

    @Test
    void aPlayerWinsOnlyOnTheirOwnTurn() throws Exception {
        for (int v : new int[]{30, 32, 34, 36}) {
            put(s, ben, BuildingType.CITY, v);
        }
        put(s, ben, BuildingType.SETTLEMENT, 38);
        put(s, ben, BuildingType.SETTLEMENT, 40);
        assertEquals(10, s.getTotalVictoryPoints(ben));
        ada.addResources(ResourceBundle.of(ResourceType.BRICK, 1, ResourceType.WOOD, 1));
        e.build(BuildingType.ROAD, s.getBoard().getVertex(4).getEdgeIds().get(0));
        assertFalse(s.isGameOver(), "Ben does not win during Ada's turn");
        e.endTurn();
        assertEquals(ben, s.getActivePlayer());
        assertEquals(Optional.of(ben), s.getWinner());
        assertEquals(TurnPhase.GAME_OVER, s.getPhase());
    }
}
