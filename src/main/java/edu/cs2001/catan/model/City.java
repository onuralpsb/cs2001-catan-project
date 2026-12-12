package edu.cs2001.catan.model;

/** A city replaces one of the owner's settlements: 2 victory points, 2 resources per producing tile. */
public final class City extends Building {

    private static final PlacementRule RULE = new CityPlacementRule();

    public City(Player owner, int vertexId) {
        super(owner, vertexId);
    }

    @Override
    public BuildingType getType() {
        return BuildingType.CITY;
    }

    @Override
    public int getVictoryPoints() {
        return 2;
    }

    @Override
    public int getProduction() {
        return 2;
    }

    @Override
    public PlacementRule getPlacementRule() {
        return RULE;
    }
}
