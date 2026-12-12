package edu.cs2001.hearthland.logic.effects;

import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.EventEffect;
import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;

/**
 * Harvest Festival (1 card): every player draws 1 resource card for each visible Settlement
 * (a settlement with no City on top of it).
 */
public final class HarvestFestivalEffect implements EventEffect {

    @Override
    public String getTitle() {
        return "Harvest Festival";
    }

    @Override
    public String getRulesText() {
        return "Every player draws 1 resource card for each visible Settlement in front of them.";
    }

    @Override
    public void resolve(GameContext context) {
        for (Player p : context.getPlayersFromActive()) {
            int settlements = p.getTableau().countVisible(BuildingType.SETTLEMENT);
            if (settlements > 0) {
                int n = context.drawResources(p, settlements);
                context.log("Harvest Festival: " + p.getName() + " draws " + n + " card(s) for "
                        + settlements + " visible settlement(s).");
            } else {
                context.log("Harvest Festival: " + p.getName() + " has no visible settlement.");
            }
        }
    }
}
