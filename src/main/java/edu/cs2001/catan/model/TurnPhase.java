package edu.cs2001.catan.model;

/** Where the game is within a turn. */
public enum TurnPhase {
    SETUP_SETTLEMENT("Setup: place a settlement"),
    SETUP_ROAD("Setup: place a road"),
    ROLL("Roll the dice"),
    MOVE_ROBBER("Move the robber"),
    ACTION("Trade and build"),
    GAME_OVER("Game over");

    private final String displayName;

    TurnPhase(String displayName) {
        this.displayName = displayName;
    }

    public boolean isSetup() {
        return this == SETUP_SETTLEMENT || this == SETUP_ROAD;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
