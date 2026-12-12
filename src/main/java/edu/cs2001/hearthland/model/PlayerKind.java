package edu.cs2001.hearthland.model;

/** Who controls a seat. */
public enum PlayerKind {
    HUMAN("Human"),
    COMPUTER("Computer");

    private final String displayName;

    PlayerKind(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
