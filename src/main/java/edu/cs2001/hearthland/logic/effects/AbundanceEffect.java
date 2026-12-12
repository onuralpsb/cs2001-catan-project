package edu.cs2001.hearthland.logic.effects;

import edu.cs2001.hearthland.model.EventEffect;
import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;

/**
 * Abundance (1 card): every player who holds neither Longest Road nor Largest Army draws
 * 2 resource cards.
 */
public final class AbundanceEffect implements EventEffect {

    public static final int CARDS = 2;

    @Override
    public String getTitle() {
        return "Abundance";
    }

    @Override
    public String getRulesText() {
        return "Every player except the holders of Longest Road and Largest Army draws 2 resource cards.";
    }

    @Override
    public void resolve(GameContext context) {
        boolean anyone = false;
        for (Player p : context.getPlayersFromActive()) {
            if (!context.getState().holdsAnyAward(p)) {
                int n = context.drawResources(p, CARDS);
                context.log("Abundance: " + p.getName() + " draws " + n + " resource card(s).");
                anyone = true;
            }
        }
        if (!anyone) {
            context.log("Abundance: every player holds a special card, nobody draws.");
        }
    }
}
