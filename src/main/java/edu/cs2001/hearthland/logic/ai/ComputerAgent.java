package edu.cs2001.hearthland.logic.ai;

import edu.cs2001.hearthland.logic.ResourceChoices;
import edu.cs2001.hearthland.model.CharityGift;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerAgent;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.TradeOffer;

import java.util.List;

/**
 * Simple rule-based decisions for computer players.
 * <ul>
 *   <li>Robber: discard from the largest piles.</li>
 *   <li>Charity: give the most plentiful resource to the player with the fewest points.</li>
 *   <li>Trade: accept if the bot ends up with at least as many cards (counting the card drawn
 *       for trading), it owns the requested cards, and the proposer is not about to win.</li>
 * </ul>
 */
public final class ComputerAgent implements PlayerAgent {

    /** A proposer with this many points or more is considered too close to winning. */
    public static final int REFUSE_TRADES_FROM_POINTS = 6;

    @Override
    public ResourceBundle chooseDiscards(Player self, int count, GameState state) {
        return ResourceChoices.discardFromLargestPiles(self, count);
    }

    @Override
    public CharityGift chooseCharityGift(Player self, List<Player> recipients, GameState state) {
        return ResourceChoices.defaultGift(self, recipients, state);
    }

    @Override
    public boolean respondToTrade(Player self, Player proposer, TradeOffer offer, GameState state) {
        if (!self.getResources().containsAll(offer.receive())) {
            return false;
        }
        if (state.getVictoryPoints(proposer) >= REFUSE_TRADES_FROM_POINTS) {
            return false;
        }
        int cardsIn = offer.give().total() + 1; // +1 card drawn for trading
        int cardsOut = offer.receive().total();
        return cardsIn >= cardsOut;
    }
}
