package edu.cs2001.hearthland.model;

import java.util.List;

/**
 * Placement restriction of a building card. Implementations decide whether, and where,
 * a card may be placed in a player's tableau.
 */
public interface BuildRule {

    /**
     * Validates placement and resolves the settlement site the card is placed on.
     *
     * @param tableau         the builder's tableau
     * @param requestedSiteId the site chosen by the player, or {@code null}
     * @return the id of the site to build on, or {@code null} if the card needs no site
     * @throws GameRuleException if the card cannot be placed
     */
    String resolveTarget(Tableau tableau, String requestedSiteId) throws GameRuleException;

    /** Sites the card could be placed on (empty when the card does not use a site). */
    List<SettlementSite> eligibleSites(Tableau tableau);

    /** Whether the player has to choose a site for this card. */
    boolean needsTargetSite();

    /** Human readable description of the prerequisite. */
    String describe();
}
