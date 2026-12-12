package edu.cs2001.hearthland.model;

/**
 * Thrown when an operation would break a game rule or is attempted in the wrong order.
 * The message is written for the player and is shown directly in the GUI.
 * A rejected operation never changes the game state.
 */
public class GameRuleException extends Exception {

    private static final long serialVersionUID = 1L;

    public GameRuleException(String message) {
        super(message);
    }
}
