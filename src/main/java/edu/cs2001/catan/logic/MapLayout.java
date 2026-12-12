package edu.cs2001.catan.logic;

/** How the board of a new game is laid out. */
public enum MapLayout {
    /** The same balanced board every game (recommended for first games and for demonstrations). */
    STANDARD("Standard map"),
    /** Terrains, number tokens and harbors shuffled; no two red numbers (6, 8) are neighbours. */
    RANDOM("Random map");

    private final String displayName;

    MapLayout(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
