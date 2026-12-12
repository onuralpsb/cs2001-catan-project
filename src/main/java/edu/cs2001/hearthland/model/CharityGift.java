package edu.cs2001.hearthland.model;

import java.util.Objects;

/**
 * Decision made for the Charity event: which resource is given to which player.
 *
 * @param resource    resource type to give
 * @param recipientId id of the receiving player
 */
public record CharityGift(ResourceType resource, String recipientId) {

    public CharityGift {
        Objects.requireNonNull(resource, "resource");
        Objects.requireNonNull(recipientId, "recipientId");
    }
}
