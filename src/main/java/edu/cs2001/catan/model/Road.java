package edu.cs2001.catan.model;

/** A road on an edge: no points and no production, but it extends the network and counts for Longest Road. */
public final class Road extends Building {

    private static final PlacementRule RULE = new RoadPlacementRule();

    public Road(Player owner, int edgeId) {
        super(owner, edgeId);
    }

    @Override
    public BuildingType getType() {
        return BuildingType.ROAD;
    }

    @Override
    public int getVictoryPoints() {
        return 0;
    }

    @Override
    public int getProduction() {
        return 0;
    }

    @Override
    public PlacementRule getPlacementRule() {
        return RULE;
    }

    @Override
    public boolean isOnEdge() {
        return true;
    }
}
