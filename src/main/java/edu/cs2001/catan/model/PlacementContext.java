package edu.cs2001.catan.model;

/**
 * Extra information for a placement check.
 *
 * @param setup        true during the opening placement rounds (no road needed for a
 *                     settlement; nothing is paid)
 * @param anchorVertex during setup: the settlement just placed, which the road must touch;
 *                     otherwise -1
 */
public record PlacementContext(boolean setup, int anchorVertex) {

    public static final PlacementContext NORMAL = new PlacementContext(false, -1);

    public static PlacementContext setupSettlement() {
        return new PlacementContext(true, -1);
    }

    public static PlacementContext setupRoad(int anchorVertex) {
        return new PlacementContext(true, anchorVertex);
    }
}
