package edu.cs2001.catan.logic.ai;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerAgent;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.TradeOffer;

/** Decisions of a computer player outside its own actions. */
public final class ComputerAgent implements PlayerAgent {

    /** A proposer with this many public points is close to winning; the computer stops trading with them. */
    static final int LEADER_POINTS = 8;

    @Override
    public ResourceBundle chooseDiscard(GameState state, Player player, int count) {
        return GameEngine.automaticDiscard(player, count);
    }

    /**
     * Accepts if the trade brings the computer closer to its next building, or keeps it as
     * close while giving it more cards, and the proposer is not about to win.
     */
    @Override
    public boolean acceptTrade(GameState state, TradeOffer offer) {
        Player me = offer.partner();
        if (state.getPublicVictoryPoints(offer.proposer()) >= LEADER_POINTS) {
            return false;
        }
        ResourceBundle hand = me.getHand();
        if (!hand.containsAll(offer.receive())) {
            return false;
        }
        ResourceBundle after = hand.minus(offer.receive()).plus(offer.give());
        int before = Goals.missingForBestGoal(state, me, hand);
        int now = Goals.missingForBestGoal(state, me, after);
        return now < before || (now == before && offer.give().total() > offer.receive().total());
    }
}
