package edu.cs2001.hearthland.model;

import java.util.List;

/**
 * Decisions a player may have to make outside of their own actions (during events or when
 * another player proposes a trade). Implemented by the Swing GUI for human players and by
 * the computer opponent; the engine never knows which one it talks to.
 */
public interface PlayerAgent {

    /**
     * Robber: choose exactly {@code count} resource cards to discard.
     *
     * @return a bundle with {@code total() == count} that the player owns
     */
    ResourceBundle chooseDiscards(Player self, int count, GameState state);

    /** Charity: choose one owned resource and one of the eligible recipients. */
    CharityGift chooseCharityGift(Player self, List<Player> recipients, GameState state);

    /** Accept or decline a trade proposed by the active player. */
    boolean respondToTrade(Player self, Player proposer, TradeOffer offer, GameState state);
}
