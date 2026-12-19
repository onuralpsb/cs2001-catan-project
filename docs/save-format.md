# Catan save-file format (version 1)

Games are stored as UTF-8 JSON with the `.json` extension. The format is implemented by
`GameStateCodec` and `Json` and uses no third-party runtime library.

| Property | Value |
|---|---|
| Encoding | UTF-8; a leading BOM is accepted |
| Default folder | `~/Catan/saves` |
| Maximum size | 2 MiB |
| Format marker | `"format": "catan-save"` |
| Version | `1` |

The saved state includes the map and board, each player's resource hand and development cards,
placed roads and buildings, the remaining development deck, turn/phase/dice state, awards, winner,
and game log. A representative top-level structure is:

```json
{
  "format": "catan-save",
  "version": 1,
  "savedAt": "2026-12-12T12:00:00Z",
  "map": "Standard map",
  "board": {
    "tiles": [{"terrain": "FOREST", "number": 6}],
    "harbors": ["WOOD", "GENERIC"],
    "robber": 12
  },
  "players": [{
    "id": "P1",
    "name": "Ada",
    "kind": "HUMAN",
    "hand": {"BRICK": 0, "WOOD": 1, "WOOL": 0, "GRAIN": 0, "ORE": 0},
    "developmentCards": [],
    "playedCards": []
  }],
  "buildings": [{"type": "SETTLEMENT", "owner": "P1", "vertex": 3}],
  "roads": [{"owner": "P1", "edge": 4}],
  "developmentDeck": ["VP-01"],
  "turn": {
    "number": 1,
    "active": "P1",
    "phase": "ROLL",
    "phaseAfterRobber": "ACTION",
    "setupStep": 6,
    "setupAnchor": -1,
    "dice": [0, 0],
    "developmentCardPlayed": false,
    "freeRoads": 0
  },
  "awards": {"LONGEST_ROAD": null, "LARGEST_ARMY": null},
  "winner": null,
  "log": []
}
```

The example is abbreviated: a real save has every board tile and harbor, all players, and every
development card accounted for across player hands, played cards, and the deck.

## Important fields

- `board.tiles` is the island's hex list. `terrain` is a `Terrain` enum name and `number` is 2–12;
  the badlands tile uses 0. `board.harbors` stores the harbor types in coastal order and `robber`
  is the blocked tile index.
- `players[].hand` maps each resource enum (`BRICK`, `WOOD`, `WOOL`, `GRAIN`, `ORE`) to a count.
- `players[].developmentCards` contains `{ "id", "boughtOnTurn" }` objects. `playedCards` and
  `developmentDeck` contain development-card ids.
- `buildings` stores settlement/city types with owner and vertex index. `roads` stores owner and
  edge index.
- `turn.phase` is one of `SETUP_SETTLEMENT`, `SETUP_ROAD`, `ROLL`, `MOVE_ROBBER`, `ACTION`, or
  `GAME_OVER`. Dice are `[0, 0]` before a roll, otherwise two values from 1 to 6.
- `awards` contains the holders of `LONGEST_ROAD` and `LARGEST_ARMY`, or `null` when unclaimed.

## Validation and safe writes

The reader checks strict JSON syntax, field types, enum values, board dimensions and indices,
player references, unique development-card ownership, and game-state invariants before returning a
state. A bad file leaves the current game untouched. Text is UTF-8; duplicate JSON keys, malformed
escapes, unescaped control characters and nesting beyond 64 levels are rejected.

Writes go to a temporary file beside the destination. The temporary file is read back and
validated before replacement. Files.move requests an atomic replacement. If the filesystem does not support atomic moves, the application uses a regular replacement. A validation failure leaves the previous file intact.

The writer records an ISO-8601 instant in savedAt. Older version-1 files may omit it. A present invalid instant is rejected.

## Setup and award invariants

Both setup phases require dice [0, 0], developmentCardPlayed false and freeRoads 0. A sole eligible award leader must be recorded. An eligible incumbent retains a tied lead. A tie with no incumbent may remain unclaimed. Validation rejects inconsistent saves before installation or disk replacement.
