package edu.cs2001.catan.model;

/**
 * A harbor on a coastal edge. A player with a settlement or city on one of its two vertices
 * trades with the bank at 3:1 (generic harbor) or 2:1 for its resource (special harbor).
 */
public record Harbor(int edgeId, ResourceType resource) {

    public static final int GENERIC_RATE = 3;
    public static final int SPECIAL_RATE = 2;

    /** True for a 3:1 harbor that accepts any resource. */
    public boolean isGeneric() {
        return resource == null;
    }

    /** The bank rate this harbor gives for {@code type}, or 4 (no advantage). */
    public int rateFor(ResourceType type) {
        if (isGeneric()) {
            return GENERIC_RATE;
        }
        return resource == type ? SPECIAL_RATE : 4;
    }

    public String label() {
        return isGeneric() ? "3:1" : "2:1 " + resource.getDisplayName();
    }
}
