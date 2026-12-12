package edu.cs2001.catan.model;

/** The three kinds of piece, with their building cost and how many each player owns. */
public enum BuildingType {
    ROAD("Road", ResourceBundle.of(ResourceType.BRICK, 1, ResourceType.WOOD, 1), 15),
    SETTLEMENT("Settlement", ResourceBundle.of(ResourceType.BRICK, 1, ResourceType.WOOD, 1,
            ResourceType.WOOL, 1, ResourceType.GRAIN, 1), 5),
    CITY("City", ResourceBundle.of(ResourceType.GRAIN, 2, ResourceType.ORE, 3), 4);

    private final String displayName;
    private final ResourceBundle cost;
    private final int pieceLimit;

    BuildingType(String displayName, ResourceBundle cost, int pieceLimit) {
        this.displayName = displayName;
        this.cost = cost;
        this.pieceLimit = pieceLimit;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ResourceBundle getCost() {
        return cost;
    }

    /** Pieces of this type in each player's supply (15 roads, 5 settlements, 4 cities). */
    public int getPieceLimit() {
        return pieceLimit;
    }

    /** Creates a piece of this type (factory used by the engine and the save-file reader). */
    public Building create(Player owner, int location) {
        return switch (this) {
            case ROAD -> new Road(owner, location);
            case SETTLEMENT -> new Settlement(owner, location);
            case CITY -> new City(owner, location);
        };
    }

    @Override
    public String toString() {
        return displayName;
    }
}
