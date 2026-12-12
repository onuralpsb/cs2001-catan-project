package edu.cs2001.hearthland.model;

import java.util.Objects;

/** One of the 7 event cards; revealed whenever a Settlement is built. */
public final class EventCard extends Card {

    private final EventEffect effect;

    public EventCard(String id, EventEffect effect) {
        super(id);
        this.effect = Objects.requireNonNull(effect, "effect");
    }

    public EventEffect getEffect() {
        return effect;
    }

    @Override
    public String getName() {
        return effect.getTitle();
    }

    @Override
    public CardCategory getCategory() {
        return CardCategory.EVENT;
    }

    @Override
    public String getRulesText() {
        return effect.getRulesText();
    }
}
