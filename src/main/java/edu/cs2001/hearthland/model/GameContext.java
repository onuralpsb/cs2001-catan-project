package edu.cs2001.hearthland.model;

import java.util.List;

/**
 * Operations that card effects (event cards, "when built" effects, metropolis powers) may
 * perform on the running game. Implemented by the game engine.
 */
public interface GameContext {

    GameState getState();

    Player getActivePlayer();

    /** All players, starting with the active player and continuing clockwise. */
    List<Player> getPlayersFromActive();

    /**
     * Draws resource cards for a player, reshuffling the discard pile if the deck runs out.
     *
     * @return number of cards actually drawn (smaller only if no cards are left anywhere)
     */
    int drawResources(Player player, int count);

    /** Moves owned resources from a player's hand to the resource discard pile. */
    void discardResources(Player player, ResourceBundle resources);

    /** Moves one resource card from one player to another. */
    void giveResource(Player from, Player to, ResourceType type);

    int getVictoryPoints(Player player);

    /** Decision maker for a player (GUI for humans, AI for computer players). */
    PlayerAgent getAgent(Player player);

    /** Reveals the top event card and resolves it (used by Settlement). */
    void drawAndResolveEvent(Player builder);

    /** Shuffles the event deck and the event discard pile together into a new deck. */
    void reshuffleEventCards();

    /** Re-evaluates who holds Longest Road / Largest Army. */
    void updateAwards();

    void log(String message);
}
