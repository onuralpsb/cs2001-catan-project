package edu.cs2001.catan.model;

import java.util.Objects;

/**
 * A development card. Bought from the deck and kept hidden; at most one may be played per
 * turn, never in the turn it was bought. Each subclass implements its own effect in
 * {@link #play}; the engine calls it through this type.
 */
public abstract class DevelopmentCard {

    private final String id;

    protected DevelopmentCard(String id) {
        this.id = Objects.requireNonNull(id);
    }

    /** Stable id such as {@code KN-03}, used in save files. */
    public String getId() {
        return id;
    }

    public abstract DevelopmentCardKind getKind();

    public String getName() {
        return getKind().getDisplayName();
    }

    public abstract String getRulesText();

    /** False for victory-point cards, which are never played but count when you win. */
    public boolean isPlayable() {
        return true;
    }

    /** Hidden victory points while the card is in hand. */
    public int getVictoryPoints() {
        return 0;
    }

    /** True if playing the card counts towards Largest Army. */
    public boolean countsForArmy() {
        return false;
    }

    /**
     * Checks the player's choices before anything changes.
     *
     * @throws GameRuleException if the card cannot be played with these choices now
     */
    public void validate(GameContext context, DevCardChoice choice) throws GameRuleException {
        if (!isPlayable()) {
            throw new GameRuleException(getName() + " cards are not played; they count when you win.");
        }
    }

    /** Applies the effect. Called only after {@link #validate} succeeded. */
    public abstract void play(GameContext context, DevCardChoice choice);

    @Override
    public String toString() {
        return getName() + " (" + id + ")";
    }
}
