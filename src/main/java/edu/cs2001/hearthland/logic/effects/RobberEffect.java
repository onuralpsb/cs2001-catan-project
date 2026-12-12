package edu.cs2001.hearthland.logic.effects;

import edu.cs2001.hearthland.logic.ResourceChoices;
import edu.cs2001.hearthland.model.EventEffect;
import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;

/**
 * Robber (3 cards): every player holding more cards than their hand limit (7 + 1 per knight)
 * discards half of their hand, rounded down, choosing the cards themselves.
 */
public final class RobberEffect implements EventEffect {

    @Override
    public String getTitle() {
        return "Robber";
    }

    @Override
    public String getRulesText() {
        return "Every player with more than 7 resource cards (+1 per Knight they own) "
                + "discards half of their hand, rounded down.";
    }

    @Override
    public void resolve(GameContext context) {
        boolean anyone = false;
        for (Player p : context.getPlayersFromActive()) {
            int size = p.getHandSize();
            int limit = p.getHandLimit();
            if (size <= limit) {
                continue;
            }
            anyone = true;
            int toDiscard = size / 2;
            ResourceBundle choice = context.getAgent(p).chooseDiscards(p, toDiscard, context.getState());
            if (!ResourceChoices.isValidDiscard(p, choice, toDiscard)) {
                context.log(p.getName() + " made an invalid discard choice; cards were chosen automatically.");
                choice = ResourceChoices.discardFromLargestPiles(p, toDiscard);
            }
            context.discardResources(p, choice);
            context.log("Robber: " + p.getName() + " held " + size + " cards (limit " + limit
                    + ") and discarded " + toDiscard + ": " + choice + ".");
        }
        if (!anyone) {
            context.log("Robber: nobody holds more cards than their limit.");
        }
    }
}
