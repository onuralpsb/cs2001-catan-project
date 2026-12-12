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

import static edu.cs2001.catan.logic.TestFixtures.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionTest {

    private GameState s;
    private GameEngine e;
    private Player ada;
    private Player ben;
    private Player cleo;
    private HexTile eight;
    private ResourceType res;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newGame(3, 3);
        e = TestFixtures.engine(s, new ScriptedAgent());
        TestFixtures.startActionPhase(s);
        s.setDice(0, 0);
        s.setPhase(TurnPhase.ROLL);
        ada = s.getPlayers().get(0);
        ben = s.getPlayers().get(1);
        cleo = s.getPlayers().get(2);
        eight = TestFixtures.innerTile(s.getBoard(), 8);
        res = eight.getTerrain().getResource();
        put(s, ada, BuildingType.SETTLEMENT, eight.getVertexIds().get(0));
        put(s, ben, BuildingType.CITY, eight.getVertexIds().get(3));
    }

    @Test
    void settlementsProduceOneAndCitiesTwo() throws Exception {
        assertEquals(8, e.rollDice(5, 3));
        assertEquals(1, ada.getCount(res));
        assertEquals(2, ben.getCount(res));
        assertEquals(0, cleo.getHandSize());
        assertEquals(TurnPhase.ACTION, s.getPhase());
        assertEquals(ResourceType.BANK_COPIES - 3, s.getBankCount(res));
    }

    @Test
    void otherNumbersProduceNothing() throws Exception {
        e.rollDice(2, 1);
        assertEquals(0, ada.getCount(res) + ben.getCount(res));
    }

    @Test
    void theRobberBlocksItsTile() throws Exception {
        s.getBoard().setRobberHexId(eight.getId());
        e.rollDice(4, 4);
        assertEquals(0, ada.getHandSize());
        assertEquals(0, ben.getHandSize());
    }

    @Test
    void anEmptyBankPaysNobodyWhenSeveralPlayersAreOwed() throws Exception {
        cleo.addResources(ResourceBundle.single(res, ResourceType.BANK_COPIES - 1));
        e.rollDice(6, 2);
        assertEquals(0, ada.getCount(res));
        assertEquals(0, ben.getCount(res));
        assertTrue(s.getLog().get(s.getLog().size() - 1).contains("nobody receives"));
    }

    @Test
    void aSinglePlayerOwedGetsWhatIsLeft() throws Exception {
        // a fresh game where only Ben has a building next to the tile
        GameState t = TestFixtures.newGame(3, 3);
        TestFixtures.startActionPhase(t);
        t.setDice(0, 0);
        t.setPhase(TurnPhase.ROLL);
        put(t, t.getPlayers().get(1), BuildingType.CITY, eight.getVertexIds().get(3));
        t.getPlayers().get(2).addResources(ResourceBundle.single(res, ResourceType.BANK_COPIES - 1));
        TestFixtures.engine(t, new ScriptedAgent()).rollDice(4, 4);
        assertEquals(1, t.getPlayers().get(1).getCount(res));
        assertEquals(0, t.getBankCount(res));
    }

    @Test
    void diceMustBeRolledOncePerTurnAndShowOneToSix() throws Exception {
        assertThrows(GameRuleException.class, () -> e.rollDice(0, 7));
        e.rollDice(1, 2);
        GameRuleException ex = assertThrows(GameRuleException.class, e::rollDice);
        assertEquals("You have already rolled this turn.", ex.getMessage());
        e.endTurn();
        assertEquals(ben, s.getActivePlayer());
        assertEquals(TurnPhase.ROLL, s.getPhase());
        assertEquals(2, s.getTurnNumber());
        assertEquals(0, s.getRollTotal());
    }
}
