package edu.cs2001.hearthland.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * Immutable multiset of resources, used for building costs, trade offers and hand summaries.
 * All counts are validated to be non-negative.
 */
public final class ResourceBundle {

    public static final ResourceBundle EMPTY = new ResourceBundle(new EnumMap<>(ResourceType.class));

    private final EnumMap<ResourceType, Integer> counts;

    private ResourceBundle(EnumMap<ResourceType, Integer> counts) {
        this.counts = counts;
    }

    /** Creates a bundle from alternating type/count pairs, e.g. {@code of(BRICK, 1, WOOD, 1)}. */
    public static ResourceBundle of(Object... typeCountPairs) {
        if (typeCountPairs.length % 2 != 0) {
            throw new IllegalArgumentException("Arguments must be type/count pairs");
        }
        Builder b = builder();
        for (int i = 0; i < typeCountPairs.length; i += 2) {
            if (!(typeCountPairs[i] instanceof ResourceType type) || !(typeCountPairs[i + 1] instanceof Integer n)) {
                throw new IllegalArgumentException("Expected ResourceType, Integer pairs");
            }
            b.add(type, n);
        }
        return b.build();
    }

    public static ResourceBundle single(ResourceType type, int count) {
        return builder().add(type, count).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public int get(ResourceType type) {
        return counts.getOrDefault(Objects.requireNonNull(type), 0);
    }

    public int total() {
        int sum = 0;
        for (int n : counts.values()) {
            sum += n;
        }
        return sum;
    }

    public boolean isEmpty() {
        return total() == 0;
    }

    /** True if every count in {@code other} is available in this bundle. */
    public boolean containsAll(ResourceBundle other) {
        for (ResourceType t : ResourceType.values()) {
            if (get(t) < other.get(t)) {
                return false;
            }
        }
        return true;
    }

    /** Resources from {@code required} that this bundle cannot cover. */
    public ResourceBundle missing(ResourceBundle required) {
        Builder b = builder();
        for (ResourceType t : ResourceType.values()) {
            int gap = required.get(t) - get(t);
            if (gap > 0) {
                b.add(t, gap);
            }
        }
        return b.build();
    }

    public ResourceBundle plus(ResourceBundle other) {
        Builder b = builder();
        for (ResourceType t : ResourceType.values()) {
            b.add(t, get(t) + other.get(t));
        }
        return b.build();
    }

    /** Subtracts {@code other}; throws if any count would become negative. */
    public ResourceBundle minus(ResourceBundle other) {
        if (!containsAll(other)) {
            throw new IllegalArgumentException("Cannot subtract " + other + " from " + this);
        }
        Builder b = builder();
        for (ResourceType t : ResourceType.values()) {
            b.add(t, get(t) - other.get(t));
        }
        return b.build();
    }

    /** True if the two bundles share at least one resource type with a positive count. */
    public boolean overlaps(ResourceBundle other) {
        for (ResourceType t : ResourceType.values()) {
            if (get(t) > 0 && other.get(t) > 0) {
                return true;
            }
        }
        return false;
    }

    public Map<ResourceType, Integer> asMap() {
        return Collections.unmodifiableMap(counts);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ResourceBundle other)) {
            return false;
        }
        for (ResourceType t : ResourceType.values()) {
            if (get(t) != other.get(t)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int h = 1;
        for (ResourceType t : ResourceType.values()) {
            h = 31 * h + get(t);
        }
        return h;
    }

    @Override
    public String toString() {
        if (isEmpty()) {
            return "nothing";
        }
        StringJoiner j = new StringJoiner(", ");
        for (ResourceType t : ResourceType.values()) {
            if (get(t) > 0) {
                j.add(get(t) + " " + t.getDisplayName());
            }
        }
        return j.toString();
    }

    /** Mutable builder; counts must stay non-negative. */
    public static final class Builder {
        private final EnumMap<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);

        public Builder add(ResourceType type, int count) {
            Objects.requireNonNull(type, "type");
            if (count < 0) {
                throw new IllegalArgumentException("Resource count cannot be negative: " + count);
            }
            int n = counts.getOrDefault(type, 0) + count;
            if (n == 0) {
                counts.remove(type);
            } else {
                counts.put(type, n);
            }
            return this;
        }

        public ResourceBundle build() {
            return new ResourceBundle(new EnumMap<>(counts));
        }
    }
}
