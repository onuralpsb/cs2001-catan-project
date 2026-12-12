package edu.cs2001.hearthland.logic.powers;

import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.Player;

/** Side B: when you build this metropolis, draw 1 resource card for each Road in front of you. */
public final class RoadSurveyPower extends SideBPower {

    @Override
    public String getTitle() {
        return "Surveyors' Hall";
    }

    @Override
    protected String getUniqueText() {
        return "When built: draw 1 resource card for each of your Roads.";
    }

    @Override
    public void onBuilt(GameContext context, Player owner) {
        int roads = owner.getTableau().getRoadCount();
        int n = context.drawResources(owner, roads);
        context.log(getTitle() + ": " + owner.getName() + " draws " + n + " card(s) for " + roads + " road(s).");
    }
}
