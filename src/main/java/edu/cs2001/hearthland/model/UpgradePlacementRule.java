package edu.cs2001.hearthland.model;

import java.util.List;
import java.util.Objects;

/**
 * Prerequisite for Cities and Metropolises: the card must be placed on top of one of the
 * builder's sites whose visible (top) card is of the required type.
 */
public final class UpgradePlacementRule implements BuildRule {

    public static final UpgradePlacementRule ON_SETTLEMENT =
            new UpgradePlacementRule(BuildingType.CITY, BuildingType.SETTLEMENT);
    public static final UpgradePlacementRule ON_CITY =
            new UpgradePlacementRule(BuildingType.METROPOLIS, BuildingType.CITY);

    private final BuildingType built;
    private final BuildingType requiredTop;

    private UpgradePlacementRule(BuildingType built, BuildingType requiredTop) {
        this.built = Objects.requireNonNull(built);
        this.requiredTop = Objects.requireNonNull(requiredTop);
    }

    public BuildingType getRequiredTop() {
        return requiredTop;
    }

    @Override
    public String resolveTarget(Tableau tableau, String requestedSiteId) throws GameRuleException {
        List<SettlementSite> eligible = eligibleSites(tableau);
        if (eligible.isEmpty()) {
            throw new GameRuleException("A " + built + " must be built on top of a visible " + requiredTop
                    + " (one with no card on it). You have no visible " + requiredTop + ".");
        }
        if (requestedSiteId == null) {
            if (eligible.size() == 1) {
                return eligible.get(0).getId();
            }
            throw new GameRuleException("Choose which " + requiredTop + " the " + built + " is built on.");
        }
        for (SettlementSite site : eligible) {
            if (site.getId().equals(requestedSiteId)) {
                return site.getId();
            }
        }
        throw new GameRuleException("The selected site does not show a visible " + requiredTop + ".");
    }

    @Override
    public List<SettlementSite> eligibleSites(Tableau tableau) {
        return tableau.getSites().stream()
                .filter(s -> s.getTop().getType() == requiredTop)
                .toList();
    }

    @Override
    public boolean needsTargetSite() {
        return true;
    }

    @Override
    public String describe() {
        return "Must be built on top of a visible " + requiredTop + ".";
    }
}
