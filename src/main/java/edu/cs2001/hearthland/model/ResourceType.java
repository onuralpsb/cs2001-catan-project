package edu.cs2001.hearthland.model;

/**
 * The five resource types. Each constant knows how many copies of its card are in the
 * 61-card resource deck (11 + 11 + 14 + 12 + 13).
 */
public enum ResourceType {
    BRICK("Brick", 11),
    WOOD("Wood", 11),
    WOOL("Wool", 14),
    GRAIN("Grain", 12),
    ORE("Ore", 13);

    private final String displayName;
    private final int copiesInDeck;

    ResourceType(String displayName, int copiesInDeck) {
        this.displayName = displayName;
        this.copiesInDeck = copiesInDeck;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCopiesInDeck() {
        return copiesInDeck;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
