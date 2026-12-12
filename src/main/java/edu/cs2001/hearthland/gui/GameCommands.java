package edu.cs2001.hearthland.gui;

/** Commands the game table can ask the main window to perform. */
interface GameCommands {

    void produceResources();

    /** Opens the build dialog for a card in the market or the metropolis supply. */
    void build(String cardId);

    void trade();

    void endTurn();

    /** The player in front of the screen confirms the handover. */
    void revealHand();
}
