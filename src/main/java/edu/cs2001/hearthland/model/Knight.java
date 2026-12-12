package edu.cs2001.hearthland.model;

/**
 * Knight: 1 Wool + 1 Grain + 1 Ore. Raises the owner's Robber hand limit by 1 and counts
 * towards Largest Army.
 */
public final class Knight extends BuildingCard {

    public Knight(String id) {
        super(id, BuildingType.KNIGHT, false);
    }

    @Override
    public int getHandLimitBonus() {
        return 1;
    }

    @Override
    public BuildRule getBuildRule() {
        return FreePlacementRule.INSTANCE;
    }

    @Override
    public void placeInto(Tableau tableau, String siteId) {
        tableau.addKnight(this);
    }

    @Override
    public String getRulesText() {
        return "Robber: you may keep 1 more resource card before you must discard.";
    }
}
