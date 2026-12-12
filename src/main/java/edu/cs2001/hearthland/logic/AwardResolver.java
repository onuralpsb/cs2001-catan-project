package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Decides who holds Longest Road (3+ roads) and Largest Army (2+ knights).
 * <ul>
 *   <li>The first player to reach the threshold takes the card.</li>
 *   <li>It moves to another player only if that player has strictly more.</li>
 *   <li>Side-B "tie" metropolises take the card when their owner is tied for the lead.</li>
 * </ul>
 */
public final class AwardResolver {

    private AwardResolver() {
    }

    public static Optional<Player> determineHolder(GameState state, Award award) {
        Player holder = state.getAwardHolder(award).orElse(null);
        int max = 0;
        for (Player p : state.getPlayers()) {
            max = Math.max(max, award.countFor(p));
        }
        if (max < award.getThreshold()) {
            return Optional.empty();
        }
        List<Player> leaders = new ArrayList<>();
        for (Player p : state.getPlayers()) {
            if (award.countFor(p) == max) {
                leaders.add(p);
            }
        }
        for (Player p : leaders) {
            if (hasTiebreak(p, award)) {
                return Optional.of(p);
            }
        }
        if (holder != null && leaders.contains(holder)) {
            return Optional.of(holder);
        }
        if (leaders.contains(state.getActivePlayer())) {
            return Optional.of(state.getActivePlayer());
        }
        return Optional.of(leaders.get(0));
    }

    /** True if one of the player's visible metropolises wins ties for this award. */
    public static boolean hasTiebreak(Player player, Award award) {
        for (BuildingCard c : player.getTableau().getVisibleCards()) {
            if (c instanceof Metropolis m && m.getPower().getTiebreakAward().filter(award::equals).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
