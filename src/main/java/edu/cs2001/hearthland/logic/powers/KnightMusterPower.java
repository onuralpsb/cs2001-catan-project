package edu.cs2001.hearthland.logic.powers;

import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;

/** Side B: when you build this metropolis, draw 1 resource card for each Knight in front of you. */
public final class KnightMusterPower extends SideBPower {

    @Override
    public String getTitle() {
        return "Barracks";
    }

    @Override
    protected String getUniqueText() {
        return "When built: draw 1 resource card for each of your Knights.";
    }

    @Override
    public void onBuilt(GameContext context, Player owner) {
        int knights = owner.getTableau().getKnightCount();
        int n = context.drawResources(owner, knights);
        context.log(getTitle() + ": " + owner.getName() + " draws " + n + " card(s) for " + knights + " knight(s).");
    }
}
