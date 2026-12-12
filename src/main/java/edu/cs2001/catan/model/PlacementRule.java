package edu.cs2001.catan.model;

/**
 * Decides whether a player may put a piece at a location. Each piece type has its own
 * implementation; the engine calls the rule through this interface before anything changes.
 */
public interface PlacementRule {

    /**
     * Checks a placement.
     *
     * @param location vertex id (settlement, city) or edge id (road)
     * @throws GameRuleException with a message for the player if the placement is not allowed
     */
    void check(Board board, Player player, int location, PlacementContext context) throws GameRuleException;

    /** Convenience form of {@link #check} for previews and computer players. */
    default boolean allows(Board board, Player player, int location, PlacementContext context) {
        try {
            check(board, player, location, context);
            return true;
        } catch (GameRuleException e) {
            return false;
        }
    }
}
