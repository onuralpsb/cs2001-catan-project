package edu.cs2001.hearthland.model;

/** Phases of a turn. */
public enum TurnPhase {
    /** Waiting for the active player to collect resources (everybody draws). */
    PRODUCTION("1. Resource production"),
    /** Active player may trade once and build any number of times. */
    ACTION("2. Trade and build"),
    /** A player reached 7 victory points on their turn. */
    GAME_OVER("Game over");

    private final String displayName;

    TurnPhase(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
