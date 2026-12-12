package edu.cs2001.catan.model;

/** The two special awards, each worth 2 victory points. */
public enum Award {
    LONGEST_ROAD("Longest Road", 5, "a continuous road of at least 5 segments"),
    LARGEST_ARMY("Largest Army", 3, "at least 3 played knights");

    public static final int POINTS = 2;

    private final String displayName;
    private final int minimum;
    private final String requirement;

    Award(String displayName, int minimum, String requirement) {
        this.displayName = displayName;
        this.minimum = minimum;
        this.requirement = requirement;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Smallest value (road length or knights) that can earn the award. */
    public int getMinimum() {
        return minimum;
    }

    public String getRequirement() {
        return requirement;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
