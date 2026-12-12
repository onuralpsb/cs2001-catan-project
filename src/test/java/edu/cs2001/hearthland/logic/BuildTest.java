package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.TurnPhase;
import edu.cs2001.hearthland.logic.powers.KnightMusterPower;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static edu.cs2001.hearthland.model.ResourceType.BRICK;
import static edu.cs2001.hearthland.model.ResourceType.GRAIN;
import static edu.cs2001.hearthland.model.ResourceType.ORE;
import static edu.cs2001.hearthland.model.ResourceType.WOOD;
import static edu.cs2001.hearthland.model.ResourceType.WOOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildTest {

    private GameState s;
    private Player me;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newState(4, MetropolisSide.A, 21);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        me = s.getActivePlayer();
        engine = TestFixtures.engine(s);
    }

    @Test
    void buildingASettlementPaysRevealsAnEventAndRefillsTheMarket() throws GameRuleException {
        String id = TestFixtures.ensureInMarket(s, BuildingType.SETTLEMENT);
        TestFixtures.give(s, me, BuildingType.SETTLEMENT.getCost());
        int discardBefore = s.getResourceDiscard().size();
        engine.build(BuildRequest.of(id));
        assertEquals(2, me.getTableau().getSites().size());
        assertEquals(2, s.getVictoryPoints(me));
        assertEquals(discardBefore + 4, s.getResourceDiscard().size(), "the cost goes to the discard pile");
        assertTrue(s.getLog().stream().anyMatch(l -> l.startsWith("Event revealed:")), "an event was revealed");
        assertEquals(5, s.getMarket().size(), "market refilled to 5");
        assertTrue(s.findInMarket(id).isEmpty());
        assertTrue(StateValidator.validate(s).isEmpty(), StateValidator.validate(s).toString());
    }

    @Test
    void insufficientResourcesAreRejectedWithoutChangingAnything() {
        String id = TestFixtures.ensureInMarket(s, BuildingType.CITY);
        TestFixtures.give(s, me, ResourceBundle.of(GRAIN, 2, ORE, 2));
        String before = TestFixtures.snapshot(s);
        GameRuleException e = assertThrows(GameRuleException.class, () -> engine.build(BuildRequest.of(id)));
        assertTrue(e.getMessage().contains("Missing: 1 Ore"), e.getMessage());
        assertEquals(before, TestFixtures.snapshot(s));
    }

    @Test
    void cityNeedsAVisibleSettlementAndCoversIt() throws GameRuleException {
        String city = TestFixtures.ensureInMarket(s, BuildingType.CITY);
        TestFixtures.give(s, me, ResourceBundle.of(GRAIN, 4, ORE, 6));
        engine.build(BuildRequest.of(city));
        assertEquals(2, s.getVictoryPoints(me), "settlement 1 VP replaced by city 2 VP");
        String second = TestFixtures.ensureInMarket(s, BuildingType.CITY);
        GameRuleException e = assertThrows(GameRuleException.class, () -> engine.build(BuildRequest.of(second)));
        assertTrue(e.getMessage().contains("no visible Settlement"), e.getMessage());
    }

    @Test
    void metropolisNeedsACityAndSupplyIsSeparateFromTheMarket() throws GameRuleException {
        Metropolis m = s.getMetropolisSupply().get(0);
        TestFixtures.give(s, me, ResourceBundle.of(WOOL, 3, ORE, 1));
        assertThrows(GameRuleException.class, () -> engine.build(BuildRequest.of(m.getId())));
        TestFixtures.placeDirect(s, me, BuildingType.CITY);
        engine.build(BuildRequest.of(m.getId()));
        assertEquals(3, s.getVictoryPoints(me));
        assertEquals(3, s.getMetropolisSupply().size());
        assertEquals(5, s.getMarket().size());
    }

    @Test
    void sideBMetropolisIsChosenAndItsPowerResolvesWhenBuilt() throws GameRuleException {
        s = TestFixtures.newState(4, MetropolisSide.B, 21);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        me = s.getActivePlayer();
        engine = TestFixtures.engine(s);
        TestFixtures.placeDirect(s, me, BuildingType.CITY);
        TestFixtures.placeDirect(s, me, BuildingType.KNIGHT);
        TestFixtures.placeDirect(s, me, BuildingType.KNIGHT);
        engine.updateAwards();
        Metropolis barracks = s.getMetropolisSupply().stream()
                .filter(x -> x.getPower() instanceof KnightMusterPower).findFirst().orElseThrow();
        TestFixtures.give(s, me, ResourceBundle.of(WOOL, 3, ORE, 1));
        engine.build(BuildRequest.of(barracks.getId()));
        assertEquals(2, me.getHandSize(), "Barracks: 1 card per knight");
        assertEquals(3 + 2, s.getVictoryPoints(me), "metropolis + Largest Army");
    }

    @ParameterizedTest(name = "{0} road(s) -> {1}:1")
    @CsvSource({"1,4", "2,3", "3,2", "4,1", "6,1"})
    void roadExchangeRateDependsOnRoads(int roads, int rate) throws GameRuleException {
        for (int i = 1; i < roads; i++) {
            TestFixtures.placeDirect(s, me, BuildingType.ROAD);
        }
        engine.updateAwards();
        assertEquals(rate, engine.getExchangeRate(me));
        String knight = TestFixtures.ensureInMarket(s, BuildingType.KNIGHT);
        // Knight costs Wool+Grain+Ore; Grain is missing and paid with `rate` Brick
        TestFixtures.give(s, me, ResourceBundle.of(WOOL, 1, ORE, 1, BRICK, rate));
        engine.build(new BuildRequest(knight, null, new ResourceExchange(BRICK, GRAIN)));
        assertEquals(0, me.getHandSize());
        assertTrue(s.isExchangeUsed());
    }

    @Test
    void roadExchangeIsLimitedAndValidated() throws GameRuleException {
        String knight = TestFixtures.ensureInMarket(s, BuildingType.KNIGHT);
        TestFixtures.give(s, me, ResourceBundle.of(WOOL, 1, ORE, 1, BRICK, 3));
        String before = TestFixtures.snapshot(s);
        GameRuleException tooFew = assertThrows(GameRuleException.class,
                () -> engine.build(new BuildRequest(knight, null, new ResourceExchange(BRICK, GRAIN))));
        assertTrue(tooFew.getMessage().contains("needs 4 identical"), tooFew.getMessage());
        assertThrows(GameRuleException.class,
                () -> engine.build(new BuildRequest(knight, null, new ResourceExchange(BRICK, BRICK))));
        GameRuleException notMissing = assertThrows(GameRuleException.class,
                () -> engine.build(new BuildRequest(knight, null, new ResourceExchange(BRICK, WOOL))));
        assertTrue(notMissing.getMessage().contains("already have enough"), notMissing.getMessage());
        assertThrows(GameRuleException.class,
                () -> engine.build(new BuildRequest(knight, null, new ResourceExchange(BRICK, WOOD))),
                "Wood is not part of the knight's cost");
        assertEquals(before, TestFixtures.snapshot(s));

        TestFixtures.give(s, me, ResourceBundle.of(BRICK, 1));
        engine.build(new BuildRequest(knight, null, new ResourceExchange(BRICK, GRAIN)));
        String road = TestFixtures.ensureInMarket(s, BuildingType.ROAD);
        TestFixtures.give(s, me, ResourceBundle.of(WOOD, 1, ORE, 4));
        GameRuleException twice = assertThrows(GameRuleException.class,
                () -> engine.build(new BuildRequest(road, null, new ResourceExchange(ORE, BRICK))));
        assertTrue(twice.getMessage().contains("once per turn"));
    }

    @Test
    void reachingSevenPointsOnYourTurnWinsAndStopsTheGame() throws GameRuleException {
        TestFixtures.placeDirect(s, me, BuildingType.CITY);         // 2
        TestFixtures.placeDirect(s, me, BuildingType.SETTLEMENT);   // 3
        TestFixtures.placeDirect(s, me, BuildingType.ROAD);
        TestFixtures.placeDirect(s, me, BuildingType.ROAD);
        engine.updateAwards();                                      // Longest Road: 5
        assertEquals(5, s.getVictoryPoints(me));
        TestFixtures.placeDirect(s, me, BuildingType.SETTLEMENT);   // 6
        String settlement = TestFixtures.ensureInMarket(s, BuildingType.SETTLEMENT);
        TestFixtures.give(s, me, BuildingType.SETTLEMENT.getCost());
        engine.build(BuildRequest.of(settlement));
        assertEquals(TurnPhase.GAME_OVER, s.getPhase());
        assertEquals(me, s.getWinner().orElseThrow());
        assertThrows(GameRuleException.class, engine::endTurn);
        assertTrue(StateValidator.validate(s).isEmpty(), StateValidator.validate(s).toString());
    }

    @Test
    void cardNotInMarketIsRejected() {
        String hidden = s.getBuildingDeck().peek().getId();
        GameRuleException e = assertThrows(GameRuleException.class, () -> engine.build(BuildRequest.of(hidden)));
        assertTrue(e.getMessage().contains("not available"));
    }
}
