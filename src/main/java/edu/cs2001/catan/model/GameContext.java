package edu.cs2001.catan.model;

/**
 * What a development card may do to the game when it is played. The engine implements this
 * interface, so card classes never change the state directly.
 */
public interface GameContext {

    GameState getState();

    Player getActivePlayer();

    /** Cards of {@code type} left in the bank. */
    int bankCount(ResourceType type);

    /** Moves cards from the bank to a player (the caller has checked the bank). */
    void giveFromBank(Player player, ResourceType type, int count);

    /** Moves every card of {@code type} from the other players to {@code player}; returns how many. */
    int collectFromOthers(Player player, ResourceType type);

    /** The active player must now move the robber (and may steal). */
    void startRobberMove();

    /** The active player may build {@code count} roads without paying. */
    void grantFreeRoads(int count);

    /** Roads the active player still has in their supply and could place somewhere. */
    int placeableRoadCount();

    void log(String message);
}
