package edu.cs2001.hearthland.logic.powers;

import edu.cs2001.hearthland.model.MetropolisPower;
import edu.cs2001.hearthland.model.MetropolisSide;

/** Side A (all four cards identical): draw 2 extra resource cards on your turn. */
public final class StandardMetropolisPower implements MetropolisPower {

    @Override
    public String getTitle() {
        return "Metropolis";
    }

    @Override
    public String getRulesText() {
        return "Your turn: draw 2 extra resource cards.";
    }

    @Override
    public MetropolisSide getSide() {
        return MetropolisSide.A;
    }

    @Override
    public int getProductionBonus() {
        return 2;
    }
}
