package edu.cs2001.catan.model;

/**
 * Choices a player makes when playing a development card: the resources for Windfall (two,
 * may be equal) or Monopoly (first only). Other cards ignore it.
 */
public record DevCardChoice(ResourceType first, ResourceType second) {

    public static final DevCardChoice NONE = new DevCardChoice(null, null);

    public static DevCardChoice of(ResourceType first) {
        return new DevCardChoice(first, null);
    }

    public static DevCardChoice of(ResourceType first, ResourceType second) {
        return new DevCardChoice(first, second);
    }
}
