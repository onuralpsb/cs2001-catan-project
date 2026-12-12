package edu.cs2001.hearthland.model;

/**
 * City: 2 Grain + 3 Ore, built on top of a visible Settlement. Worth 2 victory points; the
 * covered Settlement no longer counts. Gives the owner 1 extra resource in their own
 * production phase.
 */
public final class City extends BuildingCard {

    public City(String id) {
        super(id, BuildingType.CITY, false);
    }

    @Override
    public int getVictoryPoints() {
        return 2;
    }

    @Override
    public int getProductionBonus() {
        return 1;
    }

    @Override
    public BuildRule getBuildRule() {
        return UpgradePlacementRule.ON_SETTLEMENT;
    }

    @Override
    public void placeInto(Tableau tableau, String siteId) {
        tableau.upgradeSite(siteId, this);
    }

    @Override
    public String getRulesText() {
        return "2 victory points. Build on a visible Settlement. Your turn: draw 1 extra resource.";
    }
}
