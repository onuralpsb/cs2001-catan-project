package edu.cs2001.hearthland.model;

/**
 * Settlement: 1 Brick + 1 Wood + 1 Wool + 1 Grain. Worth 1 victory point while visible.
 * Building one immediately reveals and resolves an event card.
 */
public final class Settlement extends BuildingCard {

    public Settlement(String id, boolean startingCard) {
        super(id, BuildingType.SETTLEMENT, startingCard);
    }

    @Override
    public int getVictoryPoints() {
        return 1;
    }

    @Override
    public BuildRule getBuildRule() {
        return FreePlacementRule.INSTANCE;
    }

    @Override
    public void placeInto(Tableau tableau, String siteId) {
        tableau.addSettlement(this);
    }

    @Override
    public void onBuilt(GameContext context, Player owner) {
        context.drawAndResolveEvent(owner);
    }

    @Override
    public String getRulesText() {
        return "1 victory point. When built: reveal and resolve an event card.";
    }
}
