package edu.cs2001.hearthland.logic.powers;

import edu.cs2001.hearthland.model.MetropolisPower;
import edu.cs2001.hearthland.model.MetropolisSide;

/**
 * Shared behaviour of the four side-B metropolis cards: each gives 1 extra resource on your
 * turn in addition to its unique power.
 */
public abstract class SideBPower implements MetropolisPower {

    @Override
    public final MetropolisSide getSide() {
        return MetropolisSide.B;
    }

    @Override
    public final int getProductionBonus() {
        return 1;
    }

    /** Unique part of the rules text. */
    protected abstract String getUniqueText();

    @Override
    public final String getRulesText() {
        return getUniqueText() + " Your turn: draw 1 extra resource card.";
    }
}
