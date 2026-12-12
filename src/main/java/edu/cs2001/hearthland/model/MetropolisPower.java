package edu.cs2001.hearthland.model;

import java.util.Optional;

/**
 * The printed effect of one metropolis card side. Implementations live in the logic package;
 * a {@link Metropolis} delegates to its power, so new metropolis abilities can be added
 * without changing the engine.
 */
public interface MetropolisPower {

    /** Short title shown on the card. */
    String getTitle();

    /** Rules text shown on the card. */
    String getRulesText();

    MetropolisSide getSide();

    /** Extra resources the owner draws in their own production phase. */
    int getProductionBonus();

    /** Effect when the metropolis is built (default: none). */
    default void onBuilt(GameContext context, Player owner) {
        // no immediate effect
    }

    /** Special-point card this metropolis wins on a tie, if any. */
    default Optional<Award> getTiebreakAward() {
        return Optional.empty();
    }
}
