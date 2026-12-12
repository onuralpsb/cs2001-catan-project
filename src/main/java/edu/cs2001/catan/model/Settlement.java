package edu.cs2001.catan.model;

/** A settlement on a vertex: 1 victory point, 1 resource per producing adjacent tile. */
public final class Settlement extends Building {

    private static final PlacementRule RULE = new SettlementPlacementRule();

    public Settlement(Player owner, int vertexId) {
        super(owner, vertexId);
    }

    @Override
    public BuildingType getType() {
        return BuildingType.SETTLEMENT;
    }

    @Override
    public int getVictoryPoints() {
        return 1;
    }

    @Override
    public int getProduction() {
        return 1;
    }

    @Override
    public PlacementRule getPlacementRule() {
        return RULE;
    }
}
