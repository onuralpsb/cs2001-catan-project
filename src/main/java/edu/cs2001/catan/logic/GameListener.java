package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.GameState;

/** Observer notified after every successful change of the game state. */
public interface GameListener {

    void gameChanged(GameState state);
}
