package edu.cs2001.catan.gui;

import edu.cs2001.catan.model.BuildingType;

/** Actions the control panel and the board can trigger; implemented by {@link MainFrame}. */
interface GameCommands {

    void rollDice();

    /** Starts placing a piece: the board then highlights the legal places. */
    void chooseBuild(BuildingType type);

    void cancelPlacement();

    /** A legal target on the board was clicked (vertex, edge or tile id, depending on the mode). */
    void boardClicked(int id);

    void buyDevelopmentCard();

    void playDevelopmentCard();

    void tradeWithPlayer();

    void tradeWithBank();

    void endTurn();

    /** The next human confirms they are in front of the screen (hot-seat). */
    void revealHand();
}
