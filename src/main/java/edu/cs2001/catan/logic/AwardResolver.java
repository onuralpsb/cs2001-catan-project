package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Decides who holds Longest Road and Largest Army.
 * <ul>
 *   <li>Nobody holds an award below its minimum (5 road segments, 3 knights).</li>
 *   <li>The holder keeps it while nobody has strictly more.</li>
 *   <li>Otherwise the single player with the highest value takes it; if several players tie
 *       for the highest value, nobody holds it until one of them is ahead.</li>
 * </ul>
 */
public final class AwardResolver {

    private AwardResolver() {
    }

    /** Value of an award for every player: road length or played knights. */
    public static Map<Player, Integer> values(GameState state, Award award) {
        Map<Player, Integer> values = new LinkedHashMap<>();
        for (Player p : state.getPlayers()) {
            values.put(p, award == Award.LONGEST_ROAD
                    ? RoadNetwork.longestRoad(state.getBoard(), p) : p.getKnightsPlayed());
        }
        return values;
    }

    /** New holder (may be {@code null}) given the current holder and every player's value. */
    public static Player resolve(Player holder, Map<Player, Integer> values, int minimum) {
        int max = values.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        if (max < minimum) {
            return null;
        }
        if (holder != null && values.getOrDefault(holder, 0) == max) {
            return holder;
        }
        List<Player> leaders = values.entrySet().stream().filter(e -> e.getValue() == max).map(Map.Entry::getKey).toList();
        return leaders.size() == 1 ? leaders.get(0) : null;
    }

    /**
     * Updates both awards in the state and logs every change.
     *
     * @return true if a holder changed
     */
    public static boolean update(GameState state) {
        boolean changed = false;
        for (Award award : Award.values()) {
            Player before = state.getAwardHolder(award).orElse(null);
            Player after = resolve(before, values(state, award), award.getMinimum());
            if (before != after) {
                state.setAwardHolder(award, after);
                changed = true;
                if (after == null) {
                    state.addLog(before.getName() + " loses " + award + "; nobody holds it now.");
                } else {
                    state.addLog(after.getName() + " takes " + award + " (+" + Award.POINTS + " VP).");
                }
            }
        }
        return changed;
    }
}
