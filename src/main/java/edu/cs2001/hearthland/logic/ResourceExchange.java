package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.ResourceType;

import java.util.Objects;

/**
 * Road exchange used while paying for a building: discard {@code rate} identical cards of
 * {@code give} to pay for one missing {@code receive}. The rate depends on the number of roads.
 *
 * @param give    resource type discarded (all cards must be identical)
 * @param receive missing resource type that is paid for
 */
public record ResourceExchange(ResourceType give, ResourceType receive) {

    public ResourceExchange {
        Objects.requireNonNull(give, "give");
        Objects.requireNonNull(receive, "receive");
    }

    @Override
    public String toString() {
        return give + " -> " + receive;
    }
}
