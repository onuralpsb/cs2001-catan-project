package edu.cs2001.hearthland.logic.effects;

import edu.cs2001.hearthland.logic.ResourceChoices;
import edu.cs2001.hearthland.model.CharityGift;
import edu.cs2001.hearthland.model.EventEffect;
import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Charity (1 card): the player(s) with the most victory points each give one resource card of
 * their choice to a player of their choice with fewer points. If everybody is tied, nothing
 * happens.
 */
public final class CharityEffect implements EventEffect {

    @Override
    public String getTitle() {
        return "Charity";
    }

    @Override
    public String getRulesText() {
        return "The player(s) with the most victory points each give 1 resource card of their choice "
                + "to a player with fewer points.";
    }

    @Override
    public void resolve(GameContext context) {
        List<Player> order = context.getPlayersFromActive();
        int max = 0;
        for (Player p : order) {
            max = Math.max(max, context.getVictoryPoints(p));
        }
        List<Player> givers = new ArrayList<>();
        List<Player> recipients = new ArrayList<>();
        for (Player p : order) {
            if (context.getVictoryPoints(p) == max) {
                givers.add(p);
            } else {
                recipients.add(p);
            }
        }
        if (recipients.isEmpty()) {
            context.log("Charity: all players have the same score, nothing happens.");
            return;
        }
        for (Player giver : givers) {
            if (giver.getHandSize() == 0) {
                context.log("Charity: " + giver.getName() + " has no resource card to give.");
                continue;
            }
            CharityGift gift = context.getAgent(giver).chooseCharityGift(giver, List.copyOf(recipients),
                    context.getState());
            if (!ResourceChoices.isValidGift(giver, gift, recipients)) {
                context.log(giver.getName() + " made an invalid charity choice; it was chosen automatically.");
                gift = ResourceChoices.defaultGift(giver, recipients, context.getState());
            }
            Player recipient = context.getState().getPlayer(gift.recipientId());
            context.giveResource(giver, recipient, gift.resource());
            context.log("Charity: " + giver.getName() + " gives 1 resource card to " + recipient.getName() + ".");
        }
    }
}
