package edu.cs2001.catan.model;

/**
 * Decisions a player makes outside their own actions: discarding when a 7 is rolled and
 * answering trade offers. Implemented by the Swing dialogs for humans and by the computer player.
 */
public interface PlayerAgent {

    /**
     * Chooses exactly {@code count} cards from {@code player}'s hand to return to the bank.
     * The engine checks the answer and falls back to a fair automatic choice if it is invalid.
     */
    ResourceBundle chooseDiscard(GameState state, Player player, int count);

    /** True if {@code offer.partner()} accepts the trade. */
    boolean acceptTrade(GameState state, TradeOffer offer);
}
