package edu.cs2001.catan.model;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.logic.GameFactory;
import edu.cs2001.catan.logic.ScriptedAgent;
import edu.cs2001.catan.logic.TestFixtures;
import edu.cs2001.catan.logic.ai.ComputerAgent;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The game uses its class hierarchies through their abstract types. */
class PolymorphismTest {

    private final Player owner = new Player("P1", "Ada", PlayerKind.HUMAN, 0);

    @Test
    void buildingsDifferInPointsProductionAndPlacementRule() {
        List<Building> pieces = List.of(new Road(owner, 3), new Settlement(owner, 3), new City(owner, 3));
        int[] points = {0, 1, 2};
        int[] production = {0, 1, 2};
        List<Class<? extends PlacementRule>> rules = List.of(RoadPlacementRule.class, SettlementPlacementRule.class, CityPlacementRule.class);
        for (int i = 0; i < pieces.size(); i++) {
            Building b = pieces.get(i);
            assertEquals(points[i], b.getVictoryPoints(), b.toString());
            assertEquals(production[i], b.getProduction(), b.toString());
            assertInstanceOf(rules.get(i), b.getPlacementRule());
            assertEquals(b.getType().getCost(), b.getCost());
            assertEquals(i == 0, b.isOnEdge());
            assertEquals(b.getType(), BuildingType.values()[i]);
        }
    }

    @Test
    void theDeckHoldsTwentyFiveCardsOfFiveSubclasses() {
        List<DevelopmentCard> deck = GameFactory.allDevelopmentCards();
        assertEquals(GameState.DEVELOPMENT_DECK_SIZE, deck.size());
        Map<DevelopmentCardKind, Integer> counts = new EnumMap<>(DevelopmentCardKind.class);
        for (DevelopmentCard c : deck) {
            counts.merge(c.getKind(), 1, Integer::sum);
            assertFalse(c.getRulesText().isBlank());
            switch (c.getKind()) {
                case KNIGHT -> assertTrue(c instanceof KnightCard && c.countsForArmy() && c.isPlayable());
                case VICTORY_POINT -> assertTrue(c instanceof VictoryPointCard && !c.isPlayable() && c.getVictoryPoints() == 1);
                case ROAD_BUILDERS -> assertInstanceOf(RoadBuildersCard.class, c);
                case WINDFALL -> assertInstanceOf(WindfallCard.class, c);
                case MONOPOLY -> assertInstanceOf(MonopolyCard.class, c);
            }
            if (c.getKind() != DevelopmentCardKind.VICTORY_POINT) {
                assertEquals(0, c.getVictoryPoints());
            }
        }
        assertEquals(Map.of(DevelopmentCardKind.KNIGHT, 14, DevelopmentCardKind.VICTORY_POINT, 5,
                DevelopmentCardKind.ROAD_BUILDERS, 2, DevelopmentCardKind.WINDFALL, 2, DevelopmentCardKind.MONOPOLY, 2), counts);
    }

    @Test
    void cardsActOnlyThroughTheGameContextInterface() throws Exception {
        GameState s = TestFixtures.newGame(3, 1);
        TestFixtures.startActionPhase(s);
        GameContext context = new GameEngine(s, new java.util.Random(1), p -> new ComputerAgent());
        DevelopmentCard windfall = DevelopmentCardKind.WINDFALL.create(1);
        windfall.validate(context, DevCardChoice.of(ResourceType.ORE, ResourceType.BRICK));
        windfall.play(context, DevCardChoice.of(ResourceType.ORE, ResourceType.BRICK));
        assertEquals(ResourceBundle.of(ResourceType.ORE, 1, ResourceType.BRICK, 1), context.getActivePlayer().getHand());
    }

    @Test
    void computerAndScriptedPlayersShareTheAgentInterface() {
        GameState s = TestFixtures.newGame(3, 1);
        Player p = s.getPlayers().get(0);
        p.addResources(ResourceBundle.of(ResourceType.WOOL, 6, ResourceType.ORE, 2));
        for (PlayerAgent agent : List.of(new ComputerAgent(), new ScriptedAgent())) {
            ResourceBundle discard = agent.chooseDiscard(s, p, 4);
            assertEquals(4, discard.total(), agent.getClass().getSimpleName());
            assertTrue(p.canAfford(discard));
        }
    }
}
