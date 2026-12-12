package edu.cs2001.hearthland.model;

import static edu.cs2001.hearthland.model.ResourceType.BRICK;
import static edu.cs2001.hearthland.model.ResourceType.GRAIN;
import static edu.cs2001.hearthland.model.ResourceType.ORE;
import static edu.cs2001.hearthland.model.ResourceType.WOOD;
import static edu.cs2001.hearthland.model.ResourceType.WOOL;

/** The five kinds of building card and their printed building costs. */
public enum BuildingType {
    ROAD("Road", ResourceBundle.of(BRICK, 1, WOOD, 1)),
    SETTLEMENT("Settlement", ResourceBundle.of(BRICK, 1, WOOD, 1, WOOL, 1, GRAIN, 1)),
    CITY("City", ResourceBundle.of(GRAIN, 2, ORE, 3)),
    METROPOLIS("Metropolis", ResourceBundle.of(WOOL, 3, ORE, 1)),
    KNIGHT("Knight", ResourceBundle.of(WOOL, 1, GRAIN, 1, ORE, 1));

    private final String displayName;
    private final ResourceBundle cost;

    BuildingType(String displayName, ResourceBundle cost) {
        this.displayName = displayName;
        this.cost = cost;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ResourceBundle getCost() {
        return cost;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
