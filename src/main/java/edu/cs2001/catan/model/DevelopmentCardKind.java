package edu.cs2001.catan.model;

import java.util.List;

/** The five kinds of development card and how many of each are in the 25-card deck. */
public enum DevelopmentCardKind {
    KNIGHT("Knight", 14, "KN"),
    VICTORY_POINT("Victory Point", 5, "VP"),
    ROAD_BUILDERS("Road Builders", 2, "RB"),
    WINDFALL("Windfall", 2, "WF"),
    MONOPOLY("Monopoly", 2, "MO");

    /** Names of the five victory-point cards (one each). */
    private static final List<String> VP_NAMES = List.of("Town Hall", "Observatory", "Granary", "Lighthouse", "Academy");

    private final String displayName;
    private final int copies;
    private final String idPrefix;

    DevelopmentCardKind(String displayName, int copies, String idPrefix) {
        this.displayName = displayName;
        this.copies = copies;
        this.idPrefix = idPrefix;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCopies() {
        return copies;
    }

    /** Creates copy number {@code index} (1-based) of this kind, with a stable id such as {@code KN-07}. */
    public DevelopmentCard create(int index) {
        if (index < 1 || index > copies) {
            throw new IllegalArgumentException(displayName + " has copies 1.." + copies);
        }
        String id = String.format("%s-%02d", idPrefix, index);
        return switch (this) {
            case KNIGHT -> new KnightCard(id);
            case VICTORY_POINT -> new VictoryPointCard(id, VP_NAMES.get(index - 1));
            case ROAD_BUILDERS -> new RoadBuildersCard(id);
            case WINDFALL -> new WindfallCard(id);
            case MONOPOLY -> new MonopolyCard(id);
        };
    }

    @Override
    public String toString() {
        return displayName;
    }
}
