package edu.cs2001.hearthland.logic.effects;

import edu.cs2001.hearthland.model.EventEffect;
import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;

/**
 * New Year (1 card): every player draws 1 resource card, then all event cards (deck and
 * discard pile, including this card) are shuffled into a new face-down event deck.
 */
public final class NewYearEffect implements EventEffect {

    @Override
    public String getTitle() {
        return "New Year";
    }

    @Override
    public String getRulesText() {
        return "Every player draws 1 resource card. Then shuffle all event cards into a new deck.";
    }

    @Override
    public void resolve(GameContext context) {
        for (Player p : context.getPlayersFromActive()) {
            context.drawResources(p, 1);
        }
        context.log("New Year: every player draws 1 resource card.");
        context.reshuffleEventCards();
        context.log("New Year: all event cards are shuffled into a new event deck.");
    }
}
