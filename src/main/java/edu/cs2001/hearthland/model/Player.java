package edu.cs2001.hearthland.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A player: stable id, validated name, controller kind, a private hand of resource cards and
 * a public tableau of built cards.
 */
public final class Player {

    public static final int MAX_NAME_LENGTH = 20;
    /** Base Robber hand limit before knights. */
    public static final int BASE_HAND_LIMIT = 7;

    private static final Pattern ID_PATTERN = Pattern.compile("P[1-4]");

    private final String id;
    private final String name;
    private final PlayerKind kind;
    private final List<ResourceCard> hand = new ArrayList<>();
    private final Tableau tableau = new Tableau();

    public Player(String id, String name, PlayerKind kind) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Player id must be P1..P4, was " + id);
        }
        this.id = id;
        this.name = validateName(name);
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /**
     * Validates and normalises a player name.
     *
     * @return the trimmed name
     * @throws IllegalArgumentException with a user-facing message if the name is invalid
     */
    public static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be empty.");
        }
        String trimmed = name.strip();
        if (trimmed.codePointCount(0, trimmed.length()) > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Player name '" + trimmed + "' is longer than "
                    + MAX_NAME_LENGTH + " characters.");
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (Character.isISOControl(trimmed.charAt(i))) {
                throw new IllegalArgumentException("Player name must not contain control characters.");
            }
        }
        return trimmed;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public PlayerKind getKind() {
        return kind;
    }

    public boolean isHuman() {
        return kind == PlayerKind.HUMAN;
    }

    public Tableau getTableau() {
        return tableau;
    }

    /** Read-only view of the hand. */
    public List<ResourceCard> getHand() {
        return Collections.unmodifiableList(hand);
    }

    public int getHandSize() {
        return hand.size();
    }

    public int count(ResourceType type) {
        int n = 0;
        for (ResourceCard c : hand) {
            if (c.getType() == type) {
                n++;
            }
        }
        return n;
    }

    /** Hand as a resource multiset. */
    public ResourceBundle getResources() {
        ResourceBundle.Builder b = ResourceBundle.builder();
        for (ResourceCard c : hand) {
            b.add(c.getType(), 1);
        }
        return b.build();
    }

    /** Robber limit: 7 plus one per knight (and any other hand-limit bonus). */
    public int getHandLimit() {
        return BASE_HAND_LIMIT + tableau.getHandLimitBonus();
    }

    public void addToHand(ResourceCard card) {
        hand.add(Objects.requireNonNull(card));
    }

    /**
     * Removes the given resources from the hand. Validated first, so the hand is unchanged if
     * the player does not own all of them.
     *
     * @return the removed cards
     */
    public List<ResourceCard> removeResources(ResourceBundle bundle) {
        if (!getResources().containsAll(bundle)) {
            throw new IllegalArgumentException(name + " does not have " + bundle);
        }
        List<ResourceCard> removed = new ArrayList<>();
        for (ResourceType t : ResourceType.values()) {
            int needed = bundle.get(t);
            Iterator<ResourceCard> it = hand.iterator();
            while (needed > 0 && it.hasNext()) {
                ResourceCard c = it.next();
                if (c.getType() == t) {
                    it.remove();
                    removed.add(c);
                    needed--;
                }
            }
        }
        return removed;
    }

    @Override
    public String toString() {
        return name;
    }
}
