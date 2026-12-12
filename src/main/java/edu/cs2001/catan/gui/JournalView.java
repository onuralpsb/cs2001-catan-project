package edu.cs2001.catan.gui;

import java.util.List;
import java.util.regex.Pattern;

/** A read-only view over the retained, chronological game events. */
enum JournalView {
    HISTORY("History") {
        @Override String render(List<String> events) {
            return String.join("\n", events);
        }
    },
    DICE("Dice statistics") {
        @Override String render(List<String> events) {
            int[] counts = new int[13];
            int rolls = 0;
            for (String line : events) {
                var match = ROLL.matcher(line);
                if (match.find()) {
                    int sum = Integer.parseInt(match.group(1)) + Integer.parseInt(match.group(2));
                    if (sum == Integer.parseInt(match.group(3))) {
                        counts[sum]++;
                        rolls++;
                    }
                }
            }
            StringBuilder out = new StringBuilder("Rolls in retained game log: ").append(rolls);
            for (int total = 2; total <= 12; total++) {
                out.append('\n').append(total).append(": ").append(counts[total]);
            }
            return out.toString();
        }
    };

    private static final Pattern ROLL = Pattern.compile(" rolls ([1-6]) \\+ ([1-6]) = (1[0-2]|[2-9])\\.$");

    private final String label;
    JournalView(String label) { this.label = label; }
    abstract String render(List<String> events);
    @Override public String toString() { return label; }
}
