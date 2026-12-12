package edu.cs2001.catan.model;

/** A city can only replace one of the player's own settlements. */
public final class CityPlacementRule implements PlacementRule {

    @Override
    public void check(Board board, Player player, int vertexId, PlacementContext context) throws GameRuleException {
        if (context.setup()) {
            throw new GameRuleException("Cities cannot be built in the setup rounds.");
        }
        if (!Board.isVertexId(vertexId)) {
            throw new GameRuleException("There is no intersection there.");
        }
        Building b = board.getBuildingAt(vertexId).orElse(null);
        if (b == null || b.getOwner() != player || b.getType() != BuildingType.SETTLEMENT) {
            throw new GameRuleException("A city must replace one of your own settlements.");
        }
    }
}
