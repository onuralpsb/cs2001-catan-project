package edu.cs2001.hearthland.model;

import java.util.List;

/** Roads, Settlements and Knights can always be placed: they have no prerequisite. */
public final class FreePlacementRule implements BuildRule {

    public static final FreePlacementRule INSTANCE = new FreePlacementRule();

    private FreePlacementRule() {
    }

    @Override
    public String resolveTarget(Tableau tableau, String requestedSiteId) {
        return null;
    }

    @Override
    public List<SettlementSite> eligibleSites(Tableau tableau) {
        return List.of();
    }

    @Override
    public boolean needsTargetSite() {
        return false;
    }

    @Override
    public String describe() {
        return "No prerequisite.";
    }
}
