package edu.cs2001.catan.model;

import java.util.Objects;

/**
 * A player's piece on the board. Subclasses differ in where they stand (vertex or edge), how
 * many victory points and resources they give, and which {@link PlacementRule} checks them.
 * The engine only uses this type, so the rules of each piece live in its own class.
 */
public abstract class Building {

    private final Player owner;
    private final int location;

    protected Building(Player owner, int location) {
        this.owner = Objects.requireNonNull(owner, "owner");
        this.location = location;
    }

    public Player getOwner() {
        return owner;
    }

    /** Vertex id for settlements and cities, edge id for roads. */
    public int getLocation() {
        return location;
    }

    public abstract BuildingType getType();

    /** Victory points this piece is worth. */
    public abstract int getVictoryPoints();

    /** Resource cards produced for each adjacent tile whose number is rolled. */
    public abstract int getProduction();

    /** The rule that decides where this kind of piece may be built. */
    public abstract PlacementRule getPlacementRule();

    /** True if the piece stands on an edge (roads), false for vertices. */
    public boolean isOnEdge() {
        return false;
    }

    public ResourceBundle getCost() {
        return getType().getCost();
    }

    @Override
    public String toString() {
        return owner.getName() + "'s " + getType().getDisplayName().toLowerCase()
                + (isOnEdge() ? " on edge " : " on vertex ") + location;
    }
}
