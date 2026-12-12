package edu.cs2001.hearthland.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * An ordered pile of cards. Index 0 is the top card. Used for draw piles and discard piles.
 *
 * @param <T> card type held by the pile
 */
public final class Deck<T extends Card> {

    private final String name;
    private final List<T> cards = new ArrayList<>();

    public Deck(String name) {
        this.name = Objects.requireNonNull(name);
    }

    public String getName() {
        return name;
    }

    public int size() {
        return cards.size();
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    /** Removes and returns the top card. */
    public T draw() {
        if (cards.isEmpty()) {
            throw new IllegalStateException(name + " is empty");
        }
        return cards.remove(0);
    }

    public T peek() {
        if (cards.isEmpty()) {
            throw new IllegalStateException(name + " is empty");
        }
        return cards.get(0);
    }

    public void addOnTop(T card) {
        cards.add(0, Objects.requireNonNull(card));
    }

    public void addToBottom(T card) {
        cards.add(Objects.requireNonNull(card));
    }

    public void addAllToBottom(Collection<? extends T> more) {
        for (T c : more) {
            addToBottom(c);
        }
    }

    /** Removes every card and returns them in order. */
    public List<T> takeAll() {
        List<T> all = new ArrayList<>(cards);
        cards.clear();
        return all;
    }

    public void shuffle(Random random) {
        Collections.shuffle(cards, random);
    }

    /** Removes a specific card (used when preparing the recommended first market). */
    public Optional<T> removeById(String id) {
        Iterator<T> it = cards.iterator();
        while (it.hasNext()) {
            T c = it.next();
            if (c.getId().equals(id)) {
                it.remove();
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    /** Read-only view, top card first. */
    public List<T> getCards() {
        return Collections.unmodifiableList(cards);
    }

    @Override
    public String toString() {
        return name + " (" + cards.size() + ")";
    }
}
