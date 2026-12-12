package edu.cs2001.catan.model;

/**
 * Terrain of a land tile, the resource it produces and how many tiles of it the board has
 * (4 + 3 + 4 + 4 + 3 + 1 = 19).
 */
public enum Terrain {
    FOREST("Forest", ResourceType.WOOD, 4),
    CLAY_PIT("Clay pit", ResourceType.BRICK, 3),
    MEADOW("Meadow", ResourceType.WOOL, 4),
    FARMLAND("Farmland", ResourceType.GRAIN, 4),
    QUARRY("Quarry", ResourceType.ORE, 3),
    BADLANDS("Badlands", null, 1);

    private final String displayName;
    private final ResourceType resource;
    private final int tileCount;

    Terrain(String displayName, ResourceType resource, int tileCount) {
        this.displayName = displayName;
        this.resource = resource;
        this.tileCount = tileCount;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** The resource produced, or {@code null} for the badlands (which produce nothing). */
    public ResourceType getResource() {
        return resource;
    }

    public boolean isProductive() {
        return resource != null;
    }

    public int getTileCount() {
        return tileCount;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
