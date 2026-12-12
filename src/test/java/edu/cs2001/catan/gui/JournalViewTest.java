package edu.cs2001.catan.gui;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
class JournalViewTest {
    @Test void statisticsCountOnlyValidRollsAndIncludeEmptyBins() {
        var report = JournalView.DICE.render(List.of("Ada rolls 1 + 1 = 2.",
                "Bora rolls 6 + 6 = 12.", "Ada rolls 2 + 5 = 7.", "Ada rolls 2 + 5 = 8.",
                "Setup complete. Ada rolls the dice."));
        assertEquals("Rolls in retained game log: 3\n2: 1\n3: 0\n4: 0\n5: 0\n6: 0\n7: 1\n8: 0\n9: 0\n10: 0\n11: 0\n12: 1", report);
    }
    @Test void historyPreservesOrder() {
        assertEquals("First\nSecond", JournalView.HISTORY.render(List.of("First","Second")));
    }
}
