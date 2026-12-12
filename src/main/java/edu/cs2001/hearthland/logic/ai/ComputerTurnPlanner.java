package edu.cs2001.hearthland.logic.ai;

import edu.cs2001.hearthland.logic.AwardResolver;
import edu.cs2001.hearthland.logic.BuildRequest;
import edu.cs2001.hearthland.logic.GameEngine;
import edu.cs2001.hearthland.logic.ResourceExchange;
import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.SettlementSite;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Chooses what a computer player builds. Every candidate (market card or metropolis, with
 * and without the road exchange) is checked with {@link GameEngine#previewBuild}, so the AI
 * can only choose legal actions. The highest-scoring candidate is returned.
 */
public final class ComputerTurnPlanner {

    private static final double EXCHANGE_PENALTY = 0.15;

    /** @return the best legal build for the active player, or empty if nothing is worth building */
    public Optional<BuildRequest> chooseBuild(GameEngine engine) {
        GameState state = engine.getState();
        Player me = state.getActivePlayer();
        List<BuildingCard> candidates = new ArrayList<>(state.getMarket());
        candidates.addAll(state.getMetropolisSupply());

        BuildRequest best = null;
        double bestScore = 0;
        for (BuildingCard card : candidates) {
            double base = score(state, me, card);
            if (base <= 0) {
                continue;
            }
            for (String site : targetOptions(card, me)) {
                for (ResourceExchange ex : exchangeOptions()) {
                    BuildRequest req = new BuildRequest(card.getId(), site, ex);
                    try {
                        engine.previewBuild(req);
                    } catch (GameRuleException notLegal) {
                        continue;
                    }
                    double s = base - (ex == null ? 0 : EXCHANGE_PENALTY);
                    if (s > bestScore) {
                        bestScore = s;
                        best = req;
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private static List<String> targetOptions(BuildingCard card, Player me) {
        List<String> sites = new ArrayList<>();
        if (!card.getBuildRule().needsTargetSite()) {
            sites.add(null);
            return sites;
        }
        for (SettlementSite s : card.getBuildRule().eligibleSites(me.getTableau())) {
            sites.add(s.getId());
        }
        return sites;
    }

    private static List<ResourceExchange> exchangeOptions() {
        List<ResourceExchange> options = new ArrayList<>();
        options.add(null);
        for (ResourceType give : ResourceType.values()) {
            for (ResourceType receive : ResourceType.values()) {
                if (give != receive) {
                    options.add(new ResourceExchange(give, receive));
                }
            }
        }
        return options;
    }

    /** Value of building a card: mainly victory points gained. */
    static double score(GameState state, Player me, BuildingCard card) {
        return switch (card.getType()) {
            case METROPOLIS -> 1.6;
            case CITY -> 1.5;
            case SETTLEMENT -> 1.2;
            case KNIGHT -> wouldTakeAward(state, me, Award.LARGEST_ARMY) ? 2.0
                    : (me.getHandSize() > me.getHandLimit() - 2 ? 0.5 : 0.3);
            case ROAD -> wouldTakeAward(state, me, Award.LONGEST_ROAD) ? 2.0
                    : (me.getTableau().getRoadCount() < 4 ? 0.4 : 0.05);
        };
    }

    private static boolean wouldTakeAward(GameState state, Player me, Award award) {
        if (state.holdsAward(me, award)) {
            return false;
        }
        int mine = award.countFor(me) + 1;
        if (mine < award.getThreshold()) {
            return false;
        }
        Optional<Player> holder = state.getAwardHolder(award);
        if (holder.isEmpty()) {
            return true;
        }
        int theirs = award.countFor(holder.get());
        return mine > theirs || (mine == theirs && AwardResolver.hasTiebreak(me, award));
    }
}
