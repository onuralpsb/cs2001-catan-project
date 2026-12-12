package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.ResourceBundle;

/**
 * Result of validating a {@link BuildRequest}: everything needed to apply it.
 *
 * @param card         card to be built
 * @param targetSiteId resolved site (City/Metropolis) or {@code null}
 * @param exchange     road exchange used, or {@code null}
 * @param discarded    every resource card that will leave the player's hand
 */
public record BuildPlan(BuildingCard card, String targetSiteId, ResourceExchange exchange,
                        ResourceBundle discarded) {
}
