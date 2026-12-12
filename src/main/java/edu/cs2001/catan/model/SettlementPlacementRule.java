package edu.cs2001.catan.model;

/**
 * Settlements go on free vertices with no building on any neighbouring vertex (distance rule).
 * Outside the setup rounds the vertex must also touch one of the player's roads.
 */
public final class SettlementPlacementRule implements PlacementRule {

    @Override
    public void check(Board board, Player player, int vertexId, PlacementContext context) throws GameRuleException {
        if (!Board.isVertexId(vertexId)) {
            throw new GameRuleException("There is no intersection there.");
        }
        if (board.getBuildingAt(vertexId).isPresent()) {
            throw new GameRuleException("This intersection is already occupied.");
        }
        for (int n : board.getVertex(vertexId).getNeighbourIds()) {
            if (board.getBuildingAt(n).isPresent()) {
                throw new GameRuleException("Distance rule: a settlement must be at least two paths away from every other settlement or city.");
            }
        }
        if (context.setup()) {
            return;
        }
        for (int e : board.getVertex(vertexId).getEdgeIds()) {
            if (board.getRoadAt(e).map(r -> r.getOwner() == player).orElse(false)) {
                return;
            }
        }
        throw new GameRuleException("A settlement must touch one of your roads.");
    }
}
