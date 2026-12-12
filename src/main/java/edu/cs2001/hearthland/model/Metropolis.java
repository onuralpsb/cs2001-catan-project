package edu.cs2001.hearthland.model;

import java.util.Objects;

/**
 * Metropolis: 3 Wool + 1 Ore, built on top of a visible City. Worth 3 victory points.
 * Its production bonus and special power come from a {@link MetropolisPower} (strategy):
 * side A gives +2 resources on your turn, each B side gives +1 and a unique power.
 * Metropolises are not part of the 5-card market; the supply is always available.
 */
public final class Metropolis extends BuildingCard {

    private final MetropolisPower power;

    public Metropolis(String id, MetropolisPower power) {
        super(id, BuildingType.METROPOLIS, false);
        this.power = Objects.requireNonNull(power, "power");
    }

    public MetropolisPower getPower() {
        return power;
    }

    @Override
    public String getName() {
        return power.getSide() == MetropolisSide.A ? "Metropolis" : "Metropolis: " + power.getTitle();
    }

    @Override
    public int getVictoryPoints() {
        return 3;
    }

    @Override
    public int getProductionBonus() {
        return power.getProductionBonus();
    }

    @Override
    public BuildRule getBuildRule() {
        return UpgradePlacementRule.ON_CITY;
    }

    @Override
    public void placeInto(Tableau tableau, String siteId) {
        tableau.upgradeSite(siteId, this);
    }

    @Override
    public void onBuilt(GameContext context, Player owner) {
        power.onBuilt(context, owner);
    }

    @Override
    public String getRulesText() {
        return "3 victory points. Build on a visible City. " + power.getRulesText();
    }
}
