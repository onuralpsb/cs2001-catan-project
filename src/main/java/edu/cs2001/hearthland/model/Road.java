package edu.cs2001.hearthland.model;

/**
 * Road: 1 Brick + 1 Wood. Gives no points on its own, but counts towards Longest Road and
 * enables the once-per-turn resource exchange while paying for a building
 * (1 road 4:1, 2 roads 3:1, 3 roads 2:1, 4+ roads 1:1).
 */
public final class Road extends BuildingCard {

    public Road(String id, boolean startingCard) {
        super(id, BuildingType.ROAD, startingCard);
    }

    @Override
    public BuildRule getBuildRule() {
        return FreePlacementRule.INSTANCE;
    }

    @Override
    public void placeInto(Tableau tableau, String siteId) {
        tableau.addRoad(this);
    }

    @Override
    public String getRulesText() {
        return "Once per turn while building: pay a missing resource with identical resources "
                + "(1 road 4:1, 2 roads 3:1, 3 roads 2:1, 4+ roads 1:1).";
    }
}
