package edu.cs2001.hearthland.logic.powers;

import edu.cs2001.hearthland.model.Award;

import java.util.Optional;

/** Side B: when you are tied for Largest Army, you take the special-point card. */
public final class ArmyTiebreakPower extends SideBPower {

    @Override
    public String getTitle() {
        return "Citadel";
    }

    @Override
    protected String getUniqueText() {
        return "When tied for Largest Army, you take the special card.";
    }

    @Override
    public Optional<Award> getTiebreakAward() {
        return Optional.of(Award.LARGEST_ARMY);
    }
}
