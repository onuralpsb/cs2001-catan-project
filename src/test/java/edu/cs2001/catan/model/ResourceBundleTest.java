package edu.cs2001.catan.model;

import org.junit.jupiter.api.Test;

import static edu.cs2001.catan.model.ResourceType.BRICK;
import static edu.cs2001.catan.model.ResourceType.GRAIN;
import static edu.cs2001.catan.model.ResourceType.ORE;
import static edu.cs2001.catan.model.ResourceType.WOOD;
import static edu.cs2001.catan.model.ResourceType.WOOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceBundleTest {

    @Test
    void arithmeticAndContainment() {
        ResourceBundle hand = ResourceBundle.of(BRICK, 2, WOOD, 1, ORE, 3);
        ResourceBundle cost = BuildingType.CITY.getCost();
        assertFalse(hand.containsAll(cost));
        assertEquals(ResourceBundle.of(GRAIN, 2), hand.missing(cost));
        assertEquals(6, hand.total());
        assertEquals(ResourceBundle.of(BRICK, 1, ORE, 3), hand.minus(ResourceBundle.of(BRICK, 1, WOOD, 1)));
        assertEquals(ResourceBundle.of(BRICK, 2, WOOD, 1, ORE, 3, WOOL, 1), hand.plus(ResourceBundle.single(WOOL, 1)));
        assertTrue(hand.overlaps(ResourceBundle.single(ORE, 1)));
        assertFalse(hand.overlaps(ResourceBundle.single(WOOL, 1)));
    }

    @Test
    void negativeCountsAreRejected() {
        ResourceBundle one = ResourceBundle.single(BRICK, 1);
        assertThrows(IllegalArgumentException.class, () -> one.minus(ResourceBundle.single(BRICK, 2)));
        assertThrows(IllegalArgumentException.class, () -> ResourceBundle.builder().add(WOOL, -1));
        assertThrows(IllegalArgumentException.class, () -> ResourceBundle.of(WOOL));
    }

    @Test
    void printedCostsMatchTheRulebook() {
        assertEquals(ResourceBundle.of(BRICK, 1, WOOD, 1), BuildingType.ROAD.getCost());
        assertEquals(ResourceBundle.of(BRICK, 1, WOOD, 1, WOOL, 1, GRAIN, 1), BuildingType.SETTLEMENT.getCost());
        assertEquals(ResourceBundle.of(GRAIN, 2, ORE, 3), BuildingType.CITY.getCost());
        assertEquals(ResourceBundle.of(WOOL, 1, GRAIN, 1, ORE, 1), GameState.DEVELOPMENT_CARD_COST);
        assertEquals(15, BuildingType.ROAD.getPieceLimit());
        assertEquals(5, BuildingType.SETTLEMENT.getPieceLimit());
        assertEquals(4, BuildingType.CITY.getPieceLimit());
    }
}
