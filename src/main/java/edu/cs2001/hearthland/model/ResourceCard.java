package edu.cs2001.hearthland.model;

import java.util.Objects;

/** One of the 61 resource cards. */
public final class ResourceCard extends Card {

    private final ResourceType type;

    public ResourceCard(String id, ResourceType type) {
        super(id);
        this.type = Objects.requireNonNull(type, "type");
    }

    public ResourceType getType() {
        return type;
    }

    @Override
    public String getName() {
        return type.getDisplayName();
    }

    @Override
    public CardCategory getCategory() {
        return CardCategory.RESOURCE;
    }

    @Override
    public String getRulesText() {
        return "Resource used to pay for buildings.";
    }
}
