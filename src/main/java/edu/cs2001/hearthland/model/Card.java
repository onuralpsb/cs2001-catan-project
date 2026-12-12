package edu.cs2001.hearthland.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Abstract base class of every physical card in the game. Each card has a stable identifier
 * (for example {@code R-BRICK-03} or {@code B-CITY-02}) that is used in save files and to
 * prove that every card exists exactly once.
 */
public abstract class Card {

    private static final Pattern ID_PATTERN = Pattern.compile("[A-Z0-9]+(-[A-Z0-9]+)*");

    private final String id;

    protected Card(String id) {
        Objects.requireNonNull(id, "id");
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid card id: '" + id + "'");
        }
        this.id = id;
    }

    public final String getId() {
        return id;
    }

    /** Short display name shown on the card face. */
    public abstract String getName();

    /** Which deck/category the card belongs to. */
    public abstract CardCategory getCategory();

    /** Rules text printed on the card. */
    public abstract String getRulesText();

    @Override
    public final boolean equals(Object o) {
        return o instanceof Card other && other.id.equals(id);
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return getName() + " [" + id + "]";
    }
}
