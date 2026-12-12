package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.CharityGift;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Validation of decisions returned by agents, plus simple automatic choices. */
public final class ResourceChoices {

    private ResourceChoices() {
    }

    public static boolean isValidDiscard(Player player, ResourceBundle choice, int count) {
        return choice != null && choice.total() == count && player.getResources().containsAll(choice);
    }

    /** Discards one card at a time from the player's largest pile. */
    public static ResourceBundle discardFromLargestPiles(Player player, int count) {
        Map<ResourceType, Integer> left = new EnumMap<>(player.getResources().asMap());
        ResourceBundle.Builder b = ResourceBundle.builder();
        for (int i = 0; i < count; i++) {
            ResourceType best = null;
            for (ResourceType t : ResourceType.values()) {
                int n = left.getOrDefault(t, 0);
                if (n > 0 && (best == null || n > left.get(best))) {
                    best = t;
                }
            }
            if (best == null) {
                break;
            }
            left.put(best, left.get(best) - 1);
            b.add(best, 1);
        }
        return b.build();
    }

    public static boolean isValidGift(Player giver, CharityGift gift, List<Player> recipients) {
        if (gift == null || giver.count(gift.resource()) == 0) {
            return false;
        }
        return recipients.stream().anyMatch(r -> r.getId().equals(gift.recipientId()));
    }

    /** Gives the most plentiful resource to the eligible player with the fewest points. */
    public static CharityGift defaultGift(Player giver, List<Player> recipients, GameState state) {
        ResourceType most = null;
        for (ResourceType t : ResourceType.values()) {
            if (giver.count(t) > 0 && (most == null || giver.count(t) > giver.count(most))) {
                most = t;
            }
        }
        if (most == null) {
            throw new IllegalStateException(giver.getName() + " has no resources");
        }
        Player poorest = recipients.get(0);
        for (Player r : recipients) {
            if (state.getVictoryPoints(r) < state.getVictoryPoints(poorest)) {
                poorest = r;
            }
        }
        return new CharityGift(most, poorest.getId());
    }
}
