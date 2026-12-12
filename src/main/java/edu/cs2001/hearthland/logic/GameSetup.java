package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Options for a new game.
 *
 * @param players           3 or 4 seats in clockwise order
 * @param metropolisSide    which metropolis side is used for the whole game
 * @param recommendedMarket first-game market (2 Settlements, 1 Knight, 1 Road, 1 City)
 * @param seed              optional random seed for a reproducible shuffle, or {@code null}
 */
public record GameSetup(List<PlayerSpec> players, MetropolisSide metropolisSide,
                        boolean recommendedMarket, Long seed) {

    public GameSetup {
        players = players == null ? List.of() : List.copyOf(players);
    }

    /** @return user-facing validation errors; empty when the setup is valid */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (players.size() < GameState.MIN_PLAYERS || players.size() > GameState.MAX_PLAYERS) {
            errors.add("Choose " + GameState.MIN_PLAYERS + " or " + GameState.MAX_PLAYERS + " players.");
        }
        Set<String> names = new HashSet<>();
        int humans = 0;
        for (int i = 0; i < players.size(); i++) {
            PlayerSpec spec = players.get(i);
            String label = "Player " + (i + 1);
            if (spec == null) {
                errors.add(label + ": missing.");
                continue;
            }
            try {
                String name = Player.validateName(spec.name());
                if (!names.add(name.toLowerCase(Locale.ROOT))) {
                    errors.add(label + ": the name '" + name + "' is already used by another player.");
                }
            } catch (IllegalArgumentException e) {
                errors.add(label + ": " + e.getMessage());
            }
            if (spec.kind() == null) {
                errors.add(label + ": choose Human or Computer.");
            } else if (spec.kind() == PlayerKind.HUMAN) {
                humans++;
            }
        }
        if (!players.isEmpty() && humans == 0) {
            errors.add("At least one player must be human.");
        }
        if (metropolisSide == null) {
            errors.add("Choose metropolis side A or B.");
        }
        return errors;
    }
}
