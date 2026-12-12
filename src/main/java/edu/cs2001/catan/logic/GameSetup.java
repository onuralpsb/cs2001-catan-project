package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Validated options for a new game.
 *
 * @param players seats in turn order (3 or 4)
 * @param layout  standard or random board
 * @param seed    optional random seed for a reproducible game; {@code null} = random
 */
public record GameSetup(List<PlayerSpec> players, MapLayout layout, Long seed) {

    public GameSetup {
        players = List.copyOf(players);
    }

    /** Every problem with these options, one message each; empty if the setup is valid. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (players.size() < 3 || players.size() > 4) {
            errors.add("A game needs 3 or 4 players.");
        }
        Set<String> seen = new HashSet<>();
        int humans = 0;
        for (int i = 0; i < players.size(); i++) {
            PlayerSpec p = players.get(i);
            String name = p.name() == null ? "" : p.name().strip();
            if (name.isEmpty()) {
                errors.add("Seat " + (i + 1) + ": the name must not be empty.");
            } else if (name.length() > Player.MAX_NAME_LENGTH) {
                errors.add("Seat " + (i + 1) + ": the name is longer than " + Player.MAX_NAME_LENGTH + " characters.");
            } else if (!seen.add(name.toLowerCase(Locale.ROOT))) {
                errors.add("Seat " + (i + 1) + ": the name '" + name + "' is already used by another seat.");
            }
            if (p.kind() == PlayerKind.HUMAN) {
                humans++;
            }
        }
        if (humans == 0) {
            errors.add("At least one seat must be played by a human.");
        }
        if (layout == null) {
            errors.add("Choose a map layout.");
        }
        return errors;
    }
}
