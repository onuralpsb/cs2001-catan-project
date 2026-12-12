package edu.cs2001.hearthland.model;

/**
 * The two special victory-point cards (2 points each). The first player to reach the
 * threshold takes the card; afterwards it moves only to a player with strictly more
 * (unless a side-B metropolis says ties win).
 */
public enum Award {
    LONGEST_ROAD("Longest Road", 3, "roads") {
        @Override
        public int countFor(Player player) {
            return player.getTableau().getRoadCount();
        }
    },
    LARGEST_ARMY("Largest Army", 2, "knights") {
        @Override
        public int countFor(Player player) {
            return player.getTableau().getKnightCount();
        }
    };

    public static final int POINTS = 2;

    private final String displayName;
    private final int threshold;
    private final String unit;

    Award(String displayName, int threshold, String unit) {
        this.displayName = displayName;
        this.threshold = threshold;
        this.unit = unit;
    }

    /** Number of roads / knights the player has towards this award. */
    public abstract int countFor(Player player);

    public String getDisplayName() {
        return displayName;
    }

    public int getThreshold() {
        return threshold;
    }

    public String getUnit() {
        return unit;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
