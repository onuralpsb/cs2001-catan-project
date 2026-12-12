package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.PlayerKind;

/** Name and controller of one seat, as entered in the new-game form. */
public record PlayerSpec(String name, PlayerKind kind) {
}
