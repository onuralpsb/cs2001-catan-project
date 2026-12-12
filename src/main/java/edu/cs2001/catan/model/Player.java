package edu.cs2001.catan.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A seat at the table: name, controller, resource hand and development cards. The hand and
 * card lists are private; changes go through validated methods and getters return copies or
 * read-only views.
 */
public final class Player {

    public static final int MAX_NAME_LENGTH = 20;

    private final String id;
    private final String name;
    private final PlayerKind kind;
    private final int seat;
    private final EnumMap<ResourceType, Integer> hand = new EnumMap<>(ResourceType.class);
    private final List<DevelopmentCard> developmentCards = new ArrayList<>();
    private final Map<String, Integer> purchaseTurn = new LinkedHashMap<>();
    private final List<DevelopmentCard> playedCards = new ArrayList<>();

    public Player(String id, String name, PlayerKind kind, int seat) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name).strip();
        if (this.name.isEmpty() || this.name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("A player name needs 1-" + MAX_NAME_LENGTH + " characters");
        }
        this.kind = Objects.requireNonNull(kind);
        if (seat < 0 || seat > 3) {
            throw new IllegalArgumentException("Seat must be 0-3");
        }
        this.seat = seat;
        for (ResourceType t : ResourceType.values()) {
            hand.put(t, 0);
        }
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

    /** Seat index 0-3; also selects the player's colour. */
    public int getSeat() {
        return seat;
    }

    // ----- resources -------------------------------------------------------------

    public ResourceBundle getHand() {
        ResourceBundle.Builder b = ResourceBundle.builder();
        hand.forEach(b::add);
        return b.build();
    }

    public int getCount(ResourceType type) {
        return hand.get(type);
    }

    public int getHandSize() {
        return hand.values().stream().mapToInt(Integer::intValue).sum();
    }

    public boolean canAfford(ResourceBundle cost) {
        return getHand().containsAll(cost);
    }

    public void addResources(ResourceBundle bundle) {
        for (ResourceType t : ResourceType.values()) {
            hand.merge(t, bundle.get(t), Integer::sum);
        }
    }

    /** Removes cards; the caller has checked {@link #canAfford}. */
    public void removeResources(ResourceBundle bundle) {
        if (!canAfford(bundle)) {
            throw new IllegalStateException(name + " does not have " + bundle);
        }
        for (ResourceType t : ResourceType.values()) {
            hand.merge(t, -bundle.get(t), Integer::sum);
        }
    }

    // ----- development cards -----------------------------------------------------

    /** Cards in hand (playable and victory-point cards), read-only. */
    public List<DevelopmentCard> getDevelopmentCards() {
        return Collections.unmodifiableList(developmentCards);
    }

    /** Played cards, face up, read-only. */
    public List<DevelopmentCard> getPlayedCards() {
        return Collections.unmodifiableList(playedCards);
    }

    public Optional<DevelopmentCard> findDevelopmentCard(String cardId) {
        return developmentCards.stream().filter(c -> c.getId().equals(cardId)).findFirst();
    }

    public void addDevelopmentCard(DevelopmentCard card, int turnBought) {
        developmentCards.add(Objects.requireNonNull(card));
        purchaseTurn.put(card.getId(), turnBought);
    }

    /** Turn in which a card in hand was bought. */
    public int getPurchaseTurn(String cardId) {
        Integer t = purchaseTurn.get(cardId);
        if (t == null) {
            throw new IllegalArgumentException(name + " does not hold " + cardId);
        }
        return t;
    }

    /** Moves a card from the hand to the played cards. */
    public void markPlayed(DevelopmentCard card) {
        if (!developmentCards.remove(card)) {
            throw new IllegalStateException(name + " does not hold " + card);
        }
        purchaseTurn.remove(card.getId());
        playedCards.add(card);
    }

    /** Restores a played card when a save file is loaded. */
    public void addPlayedCard(DevelopmentCard card) {
        playedCards.add(Objects.requireNonNull(card));
    }

    public int getKnightsPlayed() {
        return (int) playedCards.stream().filter(DevelopmentCard::countsForArmy).count();
    }

    /** Victory points from victory-point cards in hand (not visible to the others). */
    public int getHiddenVictoryPoints() {
        return developmentCards.stream().mapToInt(DevelopmentCard::getVictoryPoints).sum();
    }

    @Override
    public String toString() {
        return name;
    }
}
