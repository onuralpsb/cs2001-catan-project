package edu.cs2001.hearthland.persistence;

import edu.cs2001.hearthland.logic.CardFactory;
import edu.cs2001.hearthland.logic.StateValidator;
import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.Card;
import edu.cs2001.hearthland.model.City;
import edu.cs2001.hearthland.model.Deck;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Knight;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerKind;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.Road;
import edu.cs2001.hearthland.model.Settlement;
import edu.cs2001.hearthland.model.SettlementSite;
import edu.cs2001.hearthland.model.TurnPhase;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Converts a {@link GameState} to and from the documented JSON save format
 * (see {@code docs/save-format.md}). Cards are stored by their stable ids; decoding rebuilds
 * every card from {@link CardFactory} and checks that each id is used exactly once and that the
 * resulting state passes {@link StateValidator}.
 */
public final class GameStateCodec {

    public static final String FORMAT = "hearthland-save";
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

        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("metropolisSide", s.getMetropolisSide().name());
        root.put("settings", settings);

        Map<String, Object> turn = new LinkedHashMap<>();
        turn.put("number", s.getTurnNumber());
        turn.put("activePlayer", s.getActivePlayer().getId());
        turn.put("phase", s.getPhase().name());
        turn.put("tradeUsed", s.isTradeUsed());
        turn.put("exchangeUsed", s.isExchangeUsed());
        turn.put("winner", s.getWinner().map(Player::getId).orElse(null));
        root.put("turn", turn);

        List<Object> players = new ArrayList<>();
        for (Player p : s.getPlayers()) {
            Map<String, Object> po = new LinkedHashMap<>();
            po.put("id", p.getId());
            po.put("name", p.getName());
            po.put("kind", p.getKind().name());
            po.put("hand", ids(p.getHand()));
            po.put("roads", ids(p.getTableau().getRoads()));
            List<Object> sites = new ArrayList<>();
            for (SettlementSite site : p.getTableau().getSites()) {
                sites.add(ids(site.getStack()));
            }
            po.put("sites", sites);
            po.put("knights", ids(p.getTableau().getKnights()));
            players.add(po);
        }
        root.put("players", players);

        root.put("resourceDeck", ids(s.getResourceDeck().getCards()));
        root.put("resourceDiscard", ids(s.getResourceDiscard().getCards()));
        root.put("buildingDeck", ids(s.getBuildingDeck().getCards()));
        root.put("market", ids(s.getMarket()));
        root.put("metropolisSupply", ids(s.getMetropolisSupply()));
        root.put("eventDeck", ids(s.getEventDeck().getCards()));
        root.put("eventDiscard", ids(s.getEventDiscard().getCards()));
        root.put("box", ids(s.getBox()));

        Map<String, Object> awards = new LinkedHashMap<>();
        for (Award a : Award.values()) {
            awards.put(a.name(), s.getAwardHolder(a).map(Player::getId).orElse(null));
        }
        root.put("awards", awards);
        root.put("log", new ArrayList<Object>(s.getLog()));
        return root;
    }

    private static List<Object> ids(List<? extends Card> cards) {
        List<Object> ids = new ArrayList<>();
        for (Card c : cards) {
            ids.add(c.getId());
        }
        return ids;
    }

    // =============================================================================
    // Decoding
    // =============================================================================

    /**
     * Rebuilds a game from parsed JSON. Nothing outside the returned object is modified.
     *
     * @throws SaveFormatException if the document is not a valid, consistent save game
     */
    public static GameState decode(Object document) throws SaveFormatException {
        try {
            return new Decoder(document).decode();
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new SaveFormatException("The saved game is invalid: " + e.getMessage(), e);
        }
    }

    private static final class Decoder {
        private final Map<String, Object> root;
        private Map<String, Card> pool;
        private Set<String> known;

        Decoder(Object document) throws SaveFormatException {
            this.root = object(document, "document");
        }

        GameState decode() throws SaveFormatException {
            String format = string(root, "format");
            if (!FORMAT.equals(format)) {
                throw new SaveFormatException("This is not a Hearthland save file (format '" + format + "').");
            }
            long version = number(root, "version");
            if (version != VERSION) {
                throw new SaveFormatException("Unsupported save file version " + version
                        + ". This program reads version " + VERSION + ".");
            }
            Map<String, Object> settings = object(root.get("settings"), "settings");
            MetropolisSide side = enumValue(MetropolisSide.class, string(settings, "metropolisSide"), "metropolisSide");

            Map<String, Card> all = CardFactory.createCardSet(side).byId();
            pool = new HashMap<>(all);
            known = all.keySet();

            List<Object> playerList = list(root.get("players"), "players");
            if (playerList.size() < GameState.MIN_PLAYERS || playerList.size() > GameState.MAX_PLAYERS) {
                throw new SaveFormatException("A saved game must have 3 or 4 players, found " + playerList.size() + ".");
            }
            List<Player> players = new ArrayList<>();
            for (Object o : playerList) {
                players.add(decodePlayer(object(o, "player")));
            }
            GameState state = new GameState(players, side);

            fill(state.getResourceDeck(), "resourceDeck", ResourceCard.class);
            fill(state.getResourceDiscard(), "resourceDiscard", ResourceCard.class);
            fill(state.getBuildingDeck(), "buildingDeck", BuildingCard.class);
            for (String id : idList(root, "market")) {
                state.addToMarket(take(id, BuildingCard.class, "market"));
            }
            for (String id : idList(root, "metropolisSupply")) {
                state.addToMetropolisSupply(take(id, Metropolis.class, "metropolisSupply"));
            }
            fill(state.getEventDeck(), "eventDeck", EventCard.class);
            fill(state.getEventDiscard(), "eventDiscard", EventCard.class);
            for (String id : idList(root, "box")) {
                state.addToBox(take(id, BuildingCard.class, "box"));
            }

            Map<String, Object> awards = object(root.get("awards"), "awards");
            for (Award a : Award.values()) {
                Object holder = awards.get(a.name());
                if (holder != null) {
                    state.setAwardHolder(a, playerById(state, asString(holder, "awards." + a.name())));
                }
            }
            for (String key : awards.keySet()) {
                enumValue(Award.class, key, "awards");
            }

            Map<String, Object> turn = object(root.get("turn"), "turn");
            long number = number(turn, "number");
            if (number < 1 || number > 100_000) {
                throw new SaveFormatException("Turn number " + number + " is out of range.");
            }
            state.setTurnNumber((int) number);
            Player active = playerById(state, string(turn, "activePlayer"));
            state.setActiveIndex(state.getPlayers().indexOf(active));
            state.setPhase(enumValue(TurnPhase.class, string(turn, "phase"), "phase"));
            state.setTradeUsed(bool(turn, "tradeUsed"));
            state.setExchangeUsed(bool(turn, "exchangeUsed"));
            Object winner = turn.get("winner");
            if (winner != null) {
                state.setWinner(playerById(state, asString(winner, "winner")));
            }

            if (root.containsKey("log")) {
                for (Object line : list(root.get("log"), "log")) {
                    state.addLog(asString(line, "log entry"));
                }
            }

            if (!pool.isEmpty()) {
                throw new SaveFormatException("The saved game is missing cards: " + new TreeSet<>(pool.keySet()) + ".");
            }
            List<String> problems = StateValidator.validate(state);
            if (!problems.isEmpty()) {
                throw new SaveFormatException("The saved game is inconsistent: " + String.join(" ", problems));
            }
            return state;
        }

        private Player decodePlayer(Map<String, Object> po) throws SaveFormatException {
            Player p;
            try {
                p = new Player(string(po, "id"), string(po, "name"),
                        enumValue(PlayerKind.class, string(po, "kind"), "kind"));
            } catch (IllegalArgumentException e) {
                throw new SaveFormatException("Invalid player: " + e.getMessage());
            }
            for (String id : idList(po, "hand")) {
                p.addToHand(take(id, ResourceCard.class, p.getName() + "'s hand"));
            }
            for (String id : idList(po, "roads")) {
                take(id, Road.class, p.getName() + "'s roads").placeInto(p.getTableau(), null);
            }
            for (Object siteObj : list(po.get("sites"), "sites")) {
                List<Object> stack = list(siteObj, "site");
                if (stack.isEmpty() || stack.size() > 3) {
                    throw new SaveFormatException(p.getName() + " has a site with " + stack.size() + " cards.");
                }
                Settlement base = take(asString(stack.get(0), "site"), Settlement.class, p.getName() + "'s site");
                base.placeInto(p.getTableau(), null);
                for (int i = 1; i < stack.size(); i++) {
                    Class<? extends BuildingCard> expected = i == 1 ? City.class : Metropolis.class;
                    BuildingCard upper = take(asString(stack.get(i), "site"), expected, p.getName() + "'s site");
                    upper.placeInto(p.getTableau(), base.getId());
                }
            }
            for (String id : idList(po, "knights")) {
                take(id, Knight.class, p.getName() + "'s knights").placeInto(p.getTableau(), null);
            }
            return p;
        }

        private <T extends Card> void fill(Deck<T> deck, String key, Class<T> type) throws SaveFormatException {
            for (String id : idList(root, key)) {
                deck.addToBottom(take(id, type, key));
            }
        }

        private <T extends Card> T take(String id, Class<T> type, String where) throws SaveFormatException {
            Card c = pool.remove(id);
            if (c == null) {
                if (known.contains(id)) {
                    throw new SaveFormatException("Card " + id + " appears more than once (again in " + where + ").");
                }
                throw new SaveFormatException("Unknown card id '" + id + "' in " + where + ".");
            }
            if (!type.isInstance(c)) {
                throw new SaveFormatException("Card " + id + " cannot be in " + where + ".");
            }
            return type.cast(c);
        }

        private Player playerById(GameState state, String id) throws SaveFormatException {
            return state.findPlayer(id)
                    .orElseThrow(() -> new SaveFormatException("Unknown player id '" + id + "'."));
        }
    }

    // ----- typed access helpers --------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object o, String what) throws SaveFormatException {
        if (!(o instanceof Map)) {
            throw new SaveFormatException("Expected '" + what + "' to be a JSON object.");
        }
        return (Map<String, Object>) o;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object o, String what) throws SaveFormatException {
        if (!(o instanceof List)) {
            throw new SaveFormatException("Expected '" + what + "' to be a JSON array.");
        }
        return (List<Object>) o;
    }

    private static List<String> idList(Map<String, Object> obj, String key) throws SaveFormatException {
        List<String> ids = new ArrayList<>();
        for (Object o : list(obj.get(key), key)) {
            ids.add(asString(o, key));
        }
        return ids;
    }

    private static String asString(Object o, String what) throws SaveFormatException {
        if (!(o instanceof String s)) {
            throw new SaveFormatException("Expected '" + what + "' to be a string.");
        }
        return s;
    }

    private static String string(Map<String, Object> obj, String key) throws SaveFormatException {
        if (!obj.containsKey(key)) {
            throw new SaveFormatException("Required field '" + key + "' is missing.");
        }
        return asString(obj.get(key), key);
    }

    private static long number(Map<String, Object> obj, String key) throws SaveFormatException {
        Object o = obj.get(key);
        if (!(o instanceof Long n)) {
            throw new SaveFormatException("Required whole-number field '" + key + "' is missing or invalid.");
        }
        return n;
    }

    private static boolean bool(Map<String, Object> obj, String key) throws SaveFormatException {
        Object o = obj.get(key);
        if (!(o instanceof Boolean b)) {
            throw new SaveFormatException("Required true/false field '" + key + "' is missing or invalid.");
        }
        return b;
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, String field)
            throws SaveFormatException {
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new SaveFormatException("Unsupported value '" + value + "' for '" + field + "'.");
        }
    }
}
