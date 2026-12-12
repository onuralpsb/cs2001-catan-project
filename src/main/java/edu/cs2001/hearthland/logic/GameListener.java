package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.GameState;

/** Observer notified after every successful change of the game state. */
public interface GameListener {

    void gameChanged(GameState state);
}
