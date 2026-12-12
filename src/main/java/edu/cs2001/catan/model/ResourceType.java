package edu.cs2001.catan.model;

/** The five resource types. The bank holds {@link #BANK_COPIES} cards of each type. */
public enum ResourceType {
    BRICK("Brick"),
    WOOD("Wood"),
    WOOL("Wool"),
    GRAIN("Grain"),
    ORE("Ore");

    /** Number of cards of every resource type in the game (bank + all hands). */
    public static final int BANK_COPIES = 19;

    private final String displayName;

    ResourceType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
