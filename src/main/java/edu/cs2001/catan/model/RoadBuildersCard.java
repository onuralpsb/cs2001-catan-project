package edu.cs2001.catan.model;

/** Build two roads for free. */
public final class RoadBuildersCard extends DevelopmentCard {

    public static final int FREE_ROADS = 2;

    public RoadBuildersCard(String id) {
        super(id);
    }

    @Override
    public DevelopmentCardKind getKind() {
        return DevelopmentCardKind.ROAD_BUILDERS;
    }

    @Override
    public String getRulesText() {
        return "Build 2 roads without paying for them (fewer if you have fewer roads left).";
    }

    @Override
    public void validate(GameContext context, DevCardChoice choice) throws GameRuleException {
        super.validate(context, choice);
        if (context.placeableRoadCount() == 0) {
            throw new GameRuleException("You cannot place any road right now.");
        }
    }

    @Override
    public void play(GameContext context, DevCardChoice choice) {
        int n = Math.min(FREE_ROADS, context.placeableRoadCount());
        context.grantFreeRoads(n);
        context.log(context.getActivePlayer().getName() + " plays Road Builders and may build " + n + " free road(s).");
    }
}
