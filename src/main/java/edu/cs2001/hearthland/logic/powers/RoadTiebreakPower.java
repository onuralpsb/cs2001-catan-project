package edu.cs2001.hearthland.logic.powers;

import edu.cs2001.hearthland.model.Award;

import java.util.Optional;

/** Side B: when you are tied for Longest Road, you take the special-point card. */
public final class RoadTiebreakPower extends SideBPower {

    @Override
    public String getTitle() {
        return "Toll Gate";
    }

    @Override
    protected String getUniqueText() {
        return "When tied for Longest Road, you take the special card.";
    }

    @Override
    public Optional<Award> getTiebreakAward() {
        return Optional.of(Award.LONGEST_ROAD);
    }
}
