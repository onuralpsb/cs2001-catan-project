package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.PlayerKind;

/**
 * Seat definition entered in the new-game dialog.
 *
 * @param name player name
 * @param kind human or computer
 */
public record PlayerSpec(String name, PlayerKind kind) {
}
