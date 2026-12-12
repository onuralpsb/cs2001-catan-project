package edu.cs2001.hearthland.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTest {

    @Test
    void namesAreValidatedAndTrimmed() {
        assertEquals("Çağrı Öz", new Player("P1", "  Çağrı Öz ", PlayerKind.HUMAN).getName());
        assertThrows(IllegalArgumentException.class, () -> new Player("P1", "   ", PlayerKind.HUMAN));
        assertThrows(IllegalArgumentException.class, () -> new Player("P1", "x".repeat(21), PlayerKind.HUMAN));
        assertThrows(IllegalArgumentException.class, () -> new Player("P1", "tab\there", PlayerKind.HUMAN));
        assertThrows(IllegalArgumentException.class, () -> new Player("P9", "Ada", PlayerKind.HUMAN));
        // 20 code points including a non-BMP emoji is still allowed
        assertEquals(20, new Player("P2", "🎲" + "a".repeat(19), PlayerKind.COMPUTER).getName().codePointCount(0, 21));
    }

    @Test
    void removingResourcesIsAllOrNothing() {
        Player p = new Player("P1", "Ada", PlayerKind.HUMAN);
        p.addToHand(new ResourceCard("R-WOOL-01", ResourceType.WOOL));
        p.addToHand(new ResourceCard("R-ORE-01", ResourceType.ORE));
        assertThrows(IllegalArgumentException.class,
                () -> p.removeResources(ResourceBundle.of(ResourceType.WOOL, 1, ResourceType.GRAIN, 1)));
        assertEquals(2, p.getHandSize(), "a failed removal must not remove anything");
        assertEquals(1, p.removeResources(ResourceBundle.single(ResourceType.WOOL, 1)).size());
        assertEquals(ResourceBundle.single(ResourceType.ORE, 1), p.getResources());
    }

    @Test
    void handIsReadOnlyFromOutside() {
        Player p = new Player("P1", "Ada", PlayerKind.HUMAN);
        assertThrows(UnsupportedOperationException.class,
                () -> p.getHand().add(new ResourceCard("R-ORE-02", ResourceType.ORE)));
        assertThrows(UnsupportedOperationException.class, () -> p.getTableau().getRoads().clear());
        assertTrue(p.getHand().isEmpty());
    }
}
