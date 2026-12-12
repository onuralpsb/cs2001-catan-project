package edu.cs2001.hearthland.logic;

import java.util.Objects;

/**
 * What the active player wants to build.
 *
 * @param cardId       id of a card in the market or the metropolis supply
 * @param targetSiteId site to build a City/Metropolis on, or {@code null} to choose automatically
 *                     when there is exactly one option
 * @param exchange     optional road exchange, or {@code null}
 */
public record BuildRequest(String cardId, String targetSiteId, ResourceExchange exchange) {

    public BuildRequest {
        Objects.requireNonNull(cardId, "cardId");
    }

    public static BuildRequest of(String cardId) {
        return new BuildRequest(cardId, null, null);
    }
}
