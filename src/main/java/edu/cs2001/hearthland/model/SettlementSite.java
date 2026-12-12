package edu.cs2001.hearthland.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A stack of building cards that starts with a Settlement and may be upgraded to a City and
 * then a Metropolis. Only the top card is visible and scores. The site id is the id of the
 * bottom Settlement, so it is stable for the whole game.
 */
public final class SettlementSite {

    private final List<BuildingCard> stack = new ArrayList<>();

    public SettlementSite(Settlement base) {
        if (base == null) {
            throw new IllegalArgumentException("A site needs a settlement");
        }
        stack.add(base);
    }

    public String getId() {
        return stack.get(0).getId();
    }

    public BuildingCard getTop() {
        return stack.get(stack.size() - 1);
    }

    /** Cards from bottom (settlement) to top. */
    public List<BuildingCard> getStack() {
        return Collections.unmodifiableList(stack);
    }

    /** Puts a City on a Settlement or a Metropolis on a City. */
    void stackOnTop(BuildingCard card) {
        BuildingType top = getTop().getType();
        boolean legal = (card.getType() == BuildingType.CITY && top == BuildingType.SETTLEMENT)
                || (card.getType() == BuildingType.METROPOLIS && top == BuildingType.CITY);
        if (!legal) {
            throw new IllegalStateException("Cannot place " + card.getType() + " on " + top);
        }
        stack.add(card);
    }

    @Override
    public String toString() {
        return getTop().getName() + " (site " + getId() + ")";
    }
}
