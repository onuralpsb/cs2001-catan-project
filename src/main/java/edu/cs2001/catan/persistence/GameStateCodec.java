package edu.cs2001.catan.persistence;

import edu.cs2001.catan.logic.GameFactory;
import edu.cs2001.catan.logic.StateValidator;
import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.Building;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Harbor;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerKind;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.Road;
import edu.cs2001.catan.model.Terrain;
import edu.cs2001.catan.model.TurnPhase;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Converts a {@link GameState} to the JSON object model of {@link Json} and back. Decoding
 * checks every field and then the whole state with {@link StateValidator}; any problem is
 * reported as a {@link SaveFormatException} and no partially loaded state is returned.
 * The format is documented in {@code docs/save-format.md}.
 */
public final class GameStateCodec {

    public static final String FORMAT = "catan-save";
    public static final int VERSION = 1;

    private GameStateCodec() {
    }

    // =============================================================================
    // Encoding
    // =============================================================================

    public static Map<String, Object> encode(GameState s) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("format", FORMAT);
        root.put("version", VERSION);
        root.put("savedAt", Instant.now().toString());
        root.put("map", s.getMapDescription());

        Map<String, Object> board = new LinkedHashMap<>();
        List<Object> tiles = new ArrayList<>();
        for (HexTile t : s.getBoard().getTiles()) {
            Map<String, Object> tile = new LinkedHashMap<>();
            tile.put("terrain", t.getTerrain().name());
            tile.put("number", t.getNumber());
            tiles.add(tile);
        }
        board.put("tiles", tiles);
        List<Object> harbors = new ArrayList<>();
        for (Harbor h : s.getBoard().getHarbors()) {
            harbors.add(h.isGeneric() ? "GENERIC" : h.resource().name());
        }
        board.put("harbors", harbors);
        board.put("robber", s.getBoard().getRobberHexId());
        root.put("board", board);

        List<Object> players = new ArrayList<>();
        for (Player p : s.getPlayers()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("name", p.getName());
            m.put("kind", p.getKind().name());
            Map<String, Object> hand = new LinkedHashMap<>();
            for (ResourceType t : ResourceType.values()) {
                hand.put(t.name(), p.getCount(t));
            }
            m.put("hand", hand);
            List<Object> dev = new ArrayList<>();
            for (DevelopmentCard c : p.getDevelopmentCards()) {
                Map<String, Object> card = new LinkedHashMap<>();
                card.put("id", c.getId());
                card.put("boughtOnTurn", p.getPurchaseTurn(c.getId()));
                dev.add(card);
            }
            m.put("developmentCards", dev);
            m.put("playedCards", p.getPlayedCards().stream().map(DevelopmentCard::getId).map(Object.class::cast).toList());
            players.add(m);
        }
        root.put("players", players);

        List<Object> buildings = new ArrayList<>();
        for (Building b : s.getBoard().getBuildings()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", b.getType().name());
            m.put("owner", b.getOwner().getId());
            m.put("vertex", b.getLocation());
            buildings.add(m);
        }
        root.put("buildings", buildings);
        List<Object> roads = new ArrayList<>();
        for (Road r : s.getBoard().getRoads()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("owner", r.getOwner().getId());
            m.put("edge", r.getLocation());
            roads.add(m);
        }
        root.put("roads", roads);
        root.put("developmentDeck", s.getDevelopmentDeck().stream().map(DevelopmentCard::getId).map(Object.class::cast).toList());

        Map<String, Object> turn = new LinkedHashMap<>();
        turn.put("number", s.getTurnNumber());
        turn.put("active", s.getActivePlayer().getId());
        turn.put("phase", s.getPhase().name());
        turn.put("phaseAfterRobber", s.getPhaseAfterRobber().name());
        turn.put("setupStep", s.getSetupStep());
        turn.put("setupAnchor", s.getSetupAnchorVertex());
        turn.put("dice", List.of(s.getDie1(), s.getDie2()));
        turn.put("developmentCardPlayed", s.isDevelopmentCardPlayed());
        turn.put("freeRoads", s.getFreeRoads());
        root.put("turn", turn);

        Map<String, Object> awards = new LinkedHashMap<>();
        for (Award a : Award.values()) {
            awards.put(a.name(), s.getAwardHolder(a).map(Player::getId).orElse(null));
        }
        root.put("awards", awards);
        root.put("winner", s.getWinner().map(Player::getId).orElse(null));
        root.put("log", new ArrayList<Object>(s.getLog()));
        return root;
    }

    // =============================================================================
    // Decoding
    // =============================================================================

    public static GameState decode(Object json) throws SaveFormatException {
        Map<String, Object> root = object(json, "the file");
        Object format = root.get("format");
        if (!FORMAT.equals(format)) {
            throw new SaveFormatException("This is not a Catan save file (format '" + format + "').");
        }
        int version = integer(root, "version", 1, Integer.MAX_VALUE);
        if (version != VERSION) {
            throw new SaveFormatException("Unsupported save file version " + version + ". This program reads version " + VERSION + ".");
        }
        if (root.containsKey("savedAt")) {
            try {
                Instant.parse(string(root, "savedAt"));
            } catch (java.time.format.DateTimeParseException error) {
                throw new SaveFormatException("savedAt must be an ISO-8601 timestamp with an offset.", error);
            }
        }
        String map = string(root, "map");
        Board board = decodeBoard(object(root.get("board"), "board"));

        // players
        List<Object> playerList = list(root, "players");
        if (playerList.size() < 3 || playerList.size() > 4) {
            throw new SaveFormatException("A saved game must have 3 or 4 players, found " + playerList.size() + ".");
        }
        Map<String, DevelopmentCard> cardsById = new HashMap<>();
        for (DevelopmentCard c : GameFactory.allDevelopmentCards()) {
            cardsById.put(c.getId(), c);
        }
        Set<String> usedCards = new HashSet<>();
        List<Player> players = new ArrayList<>();
        Map<String, Player> byId = new LinkedHashMap<>();
        List<Map<String, Object>> playerObjects = new ArrayList<>();
        for (int i = 0; i < playerList.size(); i++) {
            Map<String, Object> m = object(playerList.get(i), "player " + (i + 1));
            String id = string(m, "id");
            if (byId.containsKey(id)) {
                throw new SaveFormatException("Player id '" + id + "' is used twice.");
            }
            Player p;
            try {
                p = new Player(id, string(m, "name"), enumValue(PlayerKind.class, m, "kind"), i);
            } catch (IllegalArgumentException e) {
                throw new SaveFormatException("Player " + (i + 1) + ": " + e.getMessage() + ".");
            }
            Map<String, Object> hand = object(m.get("hand"), "hand of " + id);
            ResourceBundle.Builder b = ResourceBundle.builder();
            for (ResourceType t : ResourceType.values()) {
                b.add(t, integer(hand, t.name(), 0, ResourceType.BANK_COPIES));
            }
            for (String key : hand.keySet()) {
                if (!isResourceName(key)) {
                    throw new SaveFormatException("Unknown resource '" + key + "' in the hand of " + id + ".");
                }
            }
            p.addResources(b.build());
            players.add(p);
            byId.put(id, p);
            playerObjects.add(m);
        }
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            Map<String, Object> m = playerObjects.get(i);
            for (Object o : list(m, "developmentCards")) {
                Map<String, Object> card = object(o, "development card of " + p.getId());
                DevelopmentCard c = card(cardsById, usedCards, string(card, "id"));
                p.addDevelopmentCard(c, integer(card, "boughtOnTurn", 0, Integer.MAX_VALUE));
            }
            for (Object o : list(m, "playedCards")) {
                p.addPlayedCard(card(cardsById, usedCards, stringValue(o, "played card")));
            }
        }
        List<DevelopmentCard> deck = new ArrayList<>();
        for (Object o : list(root, "developmentDeck")) {
            deck.add(card(cardsById, usedCards, stringValue(o, "development deck entry")));
        }
        Set<String> missing = new TreeSet<>(cardsById.keySet());
        missing.removeAll(usedCards);
        if (!missing.isEmpty()) {
            throw new SaveFormatException("The saved game is missing development cards: " + missing + ".");
        }

        // pieces
        for (Object o : list(root, "buildings")) {
            Map<String, Object> m = object(o, "building");
            BuildingType type = enumValue(BuildingType.class, m, "type");
            if (type == BuildingType.ROAD) {
                throw new SaveFormatException("Roads belong in the 'roads' list, not in 'buildings'.");
            }
            int vertex = integer(m, "vertex", 0, Board.VERTEX_COUNT - 1);
            if (board.getBuildingAt(vertex).isPresent()) {
                throw new SaveFormatException("There are two buildings on vertex " + vertex + ".");
            }
            board.place(type.create(player(byId, string(m, "owner")), vertex));
        }
        for (Object o : list(root, "roads")) {
            Map<String, Object> m = object(o, "road");
            int edge = integer(m, "edge", 0, Board.EDGE_COUNT - 1);
            if (board.getRoadAt(edge).isPresent()) {
                throw new SaveFormatException("There are two roads on edge " + edge + ".");
            }
            board.place(BuildingType.ROAD.create(player(byId, string(m, "owner")), edge));
        }

        GameState s = new GameState(players, board, deck, map);
        Map<String, Object> turn = object(root.get("turn"), "turn");
        s.setTurnNumber(integer(turn, "number", 0, Integer.MAX_VALUE));
        s.setActiveIndex(players.indexOf(player(byId, string(turn, "active"))));
        s.setPhase(enumValue(TurnPhase.class, turn, "phase"));
        s.setPhaseAfterRobber(enumValue(TurnPhase.class, turn, "phaseAfterRobber"));
        s.setSetupStep(integer(turn, "setupStep", 0, 2 * players.size()));
        s.setSetupAnchorVertex(integer(turn, "setupAnchor", -1, Board.VERTEX_COUNT - 1));
        List<Object> dice = list(turn, "dice");
        if (dice.size() != 2) {
            throw new SaveFormatException("'dice' must hold two numbers.");
        }
        int d1 = integerValue(dice.get(0), "dice", 0, 6);
        int d2 = integerValue(dice.get(1), "dice", 0, 6);
        if ((d1 == 0) != (d2 == 0)) {
            throw new SaveFormatException("Both dice must be 0 (not rolled) or both 1-6.");
        }
        s.setDice(d1, d2);
        s.setDevelopmentCardPlayed(bool(turn, "developmentCardPlayed"));
        s.setFreeRoads(integer(turn, "freeRoads", 0, 2));
        Map<String, Object> awards = object(root.get("awards"), "awards");
        for (Award a : Award.values()) {
            if (!awards.containsKey(a.name())) {
                throw new SaveFormatException("Missing field '" + a.name() + "' in awards.");
            }
            Object holder = awards.get(a.name());
            s.setAwardHolder(a, holder == null ? null : player(byId, stringValue(holder, a.name())));
        }
        if (!root.containsKey("winner")) {
            throw new SaveFormatException("Missing field 'winner'.");
        }
        Object winner = root.get("winner");
        s.setWinner(winner == null ? null : player(byId, stringValue(winner, "winner")));
        for (Object line : list(root, "log")) {
            s.addLog(stringValue(line, "log line"));
        }
        List<String> problems = StateValidator.validate(s);
        if (!problems.isEmpty()) {
            throw new SaveFormatException("The saved game is inconsistent: " + String.join(" ", problems));
        }
        return s;
    }

    private static Board decodeBoard(Map<String, Object> m) throws SaveFormatException {
        List<Object> tileList = list(m, "tiles");
        if (tileList.size() != Board.TILE_COUNT) {
            throw new SaveFormatException("The board must have " + Board.TILE_COUNT + " tiles, found " + tileList.size() + ".");
        }
        List<Terrain> terrains = new ArrayList<>();
        List<Integer> numbers = new ArrayList<>();
        for (Object o : tileList) {
            Map<String, Object> t = object(o, "tile");
            terrains.add(enumValue(Terrain.class, t, "terrain"));
            numbers.add(integer(t, "number", 0, 12));
        }
        List<Object> harborList = list(m, "harbors");
        if (harborList.size() != Board.HARBOR_COUNT) {
            throw new SaveFormatException("The board must have " + Board.HARBOR_COUNT + " harbors, found " + harborList.size() + ".");
        }
        List<ResourceType> harbors = new ArrayList<>();
        for (Object o : harborList) {
            String name = stringValue(o, "harbor");
            if (name.equals("GENERIC")) {
                harbors.add(null);
            } else if (isResourceName(name)) {
                harbors.add(ResourceType.valueOf(name));
            } else {
                throw new SaveFormatException("Unsupported value '" + name + "' for harbor.");
            }
        }
        try {
            return new Board(terrains, numbers, harbors, integer(m, "robber", 0, Board.TILE_COUNT - 1));
        } catch (IllegalArgumentException e) {
            throw new SaveFormatException("Invalid board: " + e.getMessage() + ".");
        }
    }

    // =============================================================================
    // Strict field access
    // =============================================================================

    private static boolean isResourceName(String name) {
        for (ResourceType t : ResourceType.values()) {
            if (t.name().equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static DevelopmentCard card(Map<String, DevelopmentCard> byId, Set<String> used, String id) throws SaveFormatException {
        DevelopmentCard c = byId.get(id);
        if (c == null) {
            throw new SaveFormatException("Unknown development card id '" + id + "'.");
        }
        if (!used.add(id)) {
            throw new SaveFormatException("Development card " + id + " appears more than once.");
        }
        return c;
    }

    private static Player player(Map<String, Player> byId, String id) throws SaveFormatException {
        Player p = byId.get(id);
        if (p == null) {
            throw new SaveFormatException("Unknown player id '" + id + "'.");
        }
        return p;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value, String what) throws SaveFormatException {
        if (!(value instanceof Map)) {
            throw new SaveFormatException("Expected an object for " + what + ".");
        }
        return (Map<String, Object>) value;
    }

    private static Object field(Map<String, Object> m, String key) throws SaveFormatException {
        if (!m.containsKey(key) || m.get(key) == null) {
            throw new SaveFormatException("Missing field '" + key + "'.");
        }
        return m.get(key);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Map<String, Object> m, String key) throws SaveFormatException {
        Object v = field(m, key);
        if (!(v instanceof List)) {
            throw new SaveFormatException("Field '" + key + "' must be a list.");
        }
        return (List<Object>) v;
    }

    private static String string(Map<String, Object> m, String key) throws SaveFormatException {
        return stringValue(field(m, key), key);
    }

    private static String stringValue(Object v, String what) throws SaveFormatException {
        if (!(v instanceof String s)) {
            throw new SaveFormatException("Field '" + what + "' must be text.");
        }
        return s;
    }

    private static boolean bool(Map<String, Object> m, String key) throws SaveFormatException {
        Object v = field(m, key);
        if (!(v instanceof Boolean b)) {
            throw new SaveFormatException("Field '" + key + "' must be true or false.");
        }
        return b;
    }

    private static int integer(Map<String, Object> m, String key, int min, int max) throws SaveFormatException {
        return integerValue(field(m, key), key, min, max);
    }

    private static int integerValue(Object v, String what, int min, int max) throws SaveFormatException {
        if (!(v instanceof Long n)) {
            throw new SaveFormatException("Field '" + what + "' must be a whole number.");
        }
        if (n < min || n > max) {
            throw new SaveFormatException("Field '" + what + "' is out of range (" + n + ").");
        }
        return n.intValue();
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, Map<String, Object> m, String key) throws SaveFormatException {
        String name = string(m, key);
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            throw new SaveFormatException("Unsupported value '" + name + "' for " + key + ".");
        }
    }
}
