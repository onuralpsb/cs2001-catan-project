# Hearthland save-file format (version 1)

Hearthland stores a game as one **JSON** document (RFC 8259) in a file with the extension
`.json`. The format is produced by `persistence.GameStateCodec` + `persistence.Json` and read
back by the same classes. No third-party library is involved.

| Property | Value |
|---|---|
| Encoding | UTF-8. A leading UTF-8 byte-order mark is tolerated and ignored. Any other invalid UTF-8 byte sequence is rejected. |
| Default folder | `~/Hearthland/saves` (created on first save; `user.home` from the JVM) |
| Maximum file size | 2 MiB (a real save is about 10 KiB) |
| Root marker | `"format": "hearthland-save"` |
| Version | `"version": 1`; any other number is rejected as *unsupported* |

## 1. Character and string rules

* Strings are written as UTF-8. Non-ASCII characters such as `Ç ğ ı ş Ö ü` or emoji are written
  as they are, not as `\u` escapes, so the file stays readable.
* The writer escapes `"` as `\"` and `\` as `\\`, and escapes every control character
  U+0000–U+001F. It uses `\n \r \t \b \f` for those five and `\u00XX` for the rest.
* The reader accepts every standard JSON escape, including `\uXXXX` and surrogate pairs
  (`🎲` = 🎲). An unescaped control character inside a string, an invalid escape, or a
  truncated `\u` escape is a syntax error.
* Player names are validated after parsing: 1–20 Unicode code points, no control characters,
  not blank after trimming.
* Numbers are whole numbers only. Fractions, exponents, leading zeros and values outside the
  64-bit range are rejected.
* Duplicate property names inside one object are rejected. Nesting is limited to 64 levels.
* Property order does not matter. The writer uses the order shown below.

## 2. Card identifiers

Every physical card of the box is stored **by its unique id**, never by value. When a file is
loaded, a fresh card set is created and each id is "taken" from it exactly once.

| Ids | Cards |
|---|---|
| `R-BRICK-01`…`R-BRICK-11`, `R-WOOD-01`…`11`, `R-WOOL-01`…`14`, `R-GRAIN-01`…`12`, `R-ORE-01`…`13` | 61 resource cards |
| `S-SETTLEMENT-1`…`4` (`S-SETTLEMENT-1` marks the first player), `S-ROAD-1`…`4` | 8 starting cards |
| `B-ROAD-01`…`10`, `B-SETTLEMENT-01`…`11`, `B-CITY-01`…`05`, `B-KNIGHT-01`…`08` | 34 building cards |
| `M-1`…`M-4` | 4 metropolis cards (the side is a game setting) |
| `E-ROBBER-1`…`3`, `E-CHARITY`, `E-ABUNDANCE`, `E-HARVEST`, `E-NEWYEAR` | 7 event cards |

## 3. Document structure

```json
{
  "format": "hearthland-save",
  "version": 1,
  "savedAt": "2026-12-12T09:50:40.176936Z",
  "settings": { "metropolisSide": "A" },
  "turn": {
    "number": 14,
    "activePlayer": "P1",
    "phase": "ACTION",
    "tradeUsed": false,
    "exchangeUsed": false,
    "winner": null
  },
  "players": [
    {
      "id": "P1",
      "name": "Onur",
      "kind": "HUMAN",
      "hand": ["R-WOOD-07", "R-GRAIN-02"],
      "roads": ["S-ROAD-1", "B-ROAD-07"],
      "sites": [ ["S-SETTLEMENT-4", "B-CITY-01"] ],
      "knights": []
    }
  ],
  "resourceDeck": ["R-ORE-05", "..."],
  "resourceDiscard": [],
  "buildingDeck": ["B-ROAD-04", "..."],
  "market": ["B-SETTLEMENT-02", "B-KNIGHT-05", "B-ROAD-06", "B-CITY-03", "B-SETTLEMENT-07"],
  "metropolisSupply": ["M-1", "M-2", "M-3", "M-4"],
  "eventDeck": ["E-ROBBER-2", "..."],
  "eventDiscard": ["E-NEWYEAR"],
  "box": [],
  "awards": { "LONGEST_ROAD": "P1", "LARGEST_ARMY": "P3" },
  "log": ["New game: 4 players, metropolis side A.", "..."]
}
```

### Field reference

| Field | Type | Meaning and constraints |
|---|---|---|
| `format` | string | Must be `hearthland-save`. |
| `version` | integer | Must be `1`. |
| `savedAt` | string | ISO-8601 instant. Informational only and not validated. |
| `settings.metropolisSide` | `"A"` / `"B"` | Which side of the metropolis cards is used. |
| `turn.number` | integer | 1 to 100 000. |
| `turn.activePlayer` | player id | Must name one of the players. |
| `turn.phase` | `PRODUCTION` / `ACTION` / `GAME_OVER` | `GAME_OVER` requires a `winner`, and a winner requires `GAME_OVER`. |
| `turn.tradeUsed`, `turn.exchangeUsed` | boolean | Once-per-turn flags for the active player. |
| `turn.winner` | player id or `null` | The winner must have at least 7 VP. |
| `players` | array, 3–4 entries | In seating order. |
| `players[].id` | `P1`…`P4` | Unique. |
| `players[].name` | string | See the name rules in section 1. |
| `players[].kind` | `HUMAN` / `COMPUTER` | Who controls the seat. |
| `players[].hand` | card ids | Resource cards only. Hidden in the GUI, but stored in plain text. |
| `players[].roads` | card ids | Road cards (starting or building). |
| `players[].sites` | array of arrays | One array per settlement stack, bottom card first: `[Settlement]`, `[Settlement, City]` or `[Settlement, City, Metropolis]`. |
| `players[].knights` | card ids | Knight cards. |
| `resourceDeck`, `resourceDiscard`, `buildingDeck`, `eventDeck`, `eventDiscard` | card ids | Index 0 is the **top** card. |
| `market` | card ids | At most 5 building cards. |
| `metropolisSupply` | card ids | Metropolis cards not yet built. |
| `box` | card ids | Starting cards removed in a 3-player game. |
| `awards` | object | Keys `LONGEST_ROAD` and/or `LARGEST_ARMY`. Each value is the holder's id. A missing key means the award is unclaimed. |
| `log` | array of strings | Optional. Game log, capped at the last 500 entries. |

## 4. Validation when loading

Loading is a **pure function**: the file is parsed and checked completely *before* the running
game is touched. If any check fails, the game on screen stays exactly as it was, and the error
dialog shows the message from the first failed check.

1. **File level**: the file must exist, must not be a folder, empty, larger than 2 MiB or
   unreadable, and must be valid UTF-8.
2. **Syntax**: the document must be strict JSON. Syntax errors report the line and column,
   e.g. `Malformed JSON at line 48, column 17`.
3. **Header**: `format` and `version` (see above).
4. **Types**: every required field must be present with the right JSON type and a known enum
   value.
5. **Cards**: every id must exist, appear exactly once across the whole file and be the right
   kind for its location (no Knight in a hand, no City at the bottom of a stack). After decoding,
   no card of the box may be missing.
6. **Game invariants** (`logic.StateValidator`): each player has exactly one starting road and
   one starting settlement; stacks are legal; metropolises use the chosen side; the box holds
   exactly the unused starting cards (never the first-player settlement); the market holds at
   most 5 building cards and is full while the building deck has cards; award holders meet the
   threshold and hold the award legitimately; trade/exchange flags are not set before production;
   phase and winner are consistent; no player has 7+ VP in a running game.

The sample folder `sample-data/malformed/` has one file for each kind of failure. The
README lists the exact message each one produces.

## 5. Writing safely

`GameFileStore.writeJson` never edits the target file in place:

1. The JSON text is produced on the Swing EDT from a consistent snapshot of the game. The
   actual disk work then runs in a `SwingWorker`.
2. The text is written to a temporary file in the **same folder** (`<name>.json.<random>.tmp`).
3. The temporary file is read back and decoded again, so a corrupt write is never installed.
4. The target's POSIX permissions are copied to the temporary file, or `rw-r--r--` is used
   for a new file.
5. The temporary file replaces the target with an atomic move (`ATOMIC_MOVE`, falling back to
   `REPLACE_EXISTING`).
6. If anything fails, the temporary file is deleted and the previous save is left untouched
   (covered by the test `failedSaveKeepsThePreviousFile`).

## 6. Compatibility

* Files written by version 1 contain every field above. `log` is the only optional field.
* A future incompatible change must increase `version`. The current reader rejects any other
  version with `Unsupported save file version N`, rather than guessing what it means.
