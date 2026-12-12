package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.Building;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevCardChoice;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.GameContext;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.PlacementContext;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerAgent;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TradeOffer;
import edu.cs2001.catan.model.TurnPhase;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * All game rules. Every public command first checks that it is allowed and throws a
 * {@link GameRuleException} (changing nothing) if not; only then does it change the state,
 * update awards, check for a winner and notify the listeners. The GUI and the computer
 * players use only these commands.
 */
public final class GameEngine implements GameContext {

    private final GameState state;
    private final Random random;
    private final Function<Player, PlayerAgent> agents;
    private final List<GameListener> listeners = new CopyOnWriteArrayList<>();

    public GameEngine(GameState state, Random random, Function<Player, PlayerAgent> agents) {
        this.state = Objects.requireNonNull(state);
        this.random = Objects.requireNonNull(random);
        this.agents = Objects.requireNonNull(agents);
    }

    @Override
    public GameState getState() {
        return state;
    }

    public void addListener(GameListener listener) {
        listeners.add(listener);
    }

    private void fireChanged() {
        for (GameListener l : listeners) {
            l.gameChanged(state);
        }
    }

    // =============================================================================
    // Queries for the GUI and the computer players
    // =============================================================================

    @Override
    public Player getActivePlayer() {
        return state.getActivePlayer();
    }

    /** The placement context of the active player right now (setup rounds or normal play). */
    public PlacementContext currentPlacementContext() {
        return switch (state.getPhase()) {
            case SETUP_SETTLEMENT -> PlacementContext.setupSettlement();
            case SETUP_ROAD -> PlacementContext.setupRoad(state.getSetupAnchorVertex());
            default -> PlacementContext.NORMAL;
        };
    }

    /** Locations where the active player may put a piece of {@code type} now (cost not considered). */
    public List<Integer> legalLocations(BuildingType type) {
        Player p = state.getActivePlayer();
        PlacementContext ctx = currentPlacementContext();
        int places = type == BuildingType.ROAD ? Board.EDGE_COUNT : Board.VERTEX_COUNT;
        List<Integer> result = new ArrayList<>();
        if (piecesLeft(p, type) == 0) {
            return result;
        }
        var rule = type.create(p, 0).getPlacementRule();
        for (int loc = 0; loc < places; loc++) {
            if (rule.allows(state.getBoard(), p, loc, ctx)) {
                result.add(loc);
            }
        }
        return result;
    }

    /** Pieces of {@code type} still in {@code player}'s supply. */
    public int piecesLeft(Player player, BuildingType type) {
        return type.getPieceLimit() - state.getBoard().count(player, type);
    }

    /** Best bank rate for the active player giving away {@code type}. */
    public int bankRate(ResourceType type) {
        return state.getBoard().bankRate(state.getActivePlayer(), type);
    }

    /** Tiles the robber may move to (every tile except its current one). */
    public List<Integer> legalRobberTiles() {
        List<Integer> tiles = new ArrayList<>();
        for (int i = 0; i < Board.TILE_COUNT; i++) {
            if (i != state.getBoard().getRobberHexId()) {
                tiles.add(i);
            }
        }
        return tiles;
    }

    /** Players the active player could steal from if the robber moved to {@code hexId}. */
    public List<Player> robberVictims(int hexId) {
        List<Player> victims = new ArrayList<>();
        for (Player p : state.getBoard().ownersAround(hexId)) {
            if (p != state.getActivePlayer() && p.getHandSize() > 0) {
                victims.add(p);
            }
        }
        return victims;
    }

    /** True if the active player may play {@code card} now (ignoring the card's own choices). */
    public boolean canPlayNow(DevelopmentCard card) {
        Player p = state.getActivePlayer();
        return (state.getPhase() == TurnPhase.ROLL || state.getPhase() == TurnPhase.ACTION)
                && !state.isDevelopmentCardPlayed() && card.isPlayable()
                && p.getDevelopmentCards().contains(card) && p.getPurchaseTurn(card.getId()) != state.getTurnNumber();
    }

    // =============================================================================
    // Setup rounds
    // =============================================================================

    public void placeSetupSettlement(int vertexId) throws GameRuleException {
        requirePhase(TurnPhase.SETUP_SETTLEMENT, "Place a road first.");
        Player p = state.getActivePlayer();
        BuildingType.SETTLEMENT.create(p, vertexId).getPlacementRule()
                .check(state.getBoard(), p, vertexId, PlacementContext.setupSettlement());
        state.getBoard().place(BuildingType.SETTLEMENT.create(p, vertexId));
        state.setSetupAnchorVertex(vertexId);
        String msg = p.getName() + " places a settlement.";
        if (state.isSecondSetupRound()) {
            ResourceBundle.Builder start = ResourceBundle.builder();
            for (int hexId : state.getBoard().getVertex(vertexId).getHexIds()) {
                HexTile t = state.getBoard().getTile(hexId);
                if (t.getTerrain().isProductive()) {
                    start.add(t.getTerrain().getResource(), 1);
                }
            }
            ResourceBundle gained = start.build();
            p.addResources(gained);
            msg += gained.isEmpty() ? "" : " Starting resources: " + gained + ".";
        }
        state.setPhase(TurnPhase.SETUP_ROAD);
        state.addLog(msg);
        fireChanged();
    }

    public void placeSetupRoad(int edgeId) throws GameRuleException {
        requirePhase(TurnPhase.SETUP_ROAD, "Place a settlement first.");
        Player p = state.getActivePlayer();
        BuildingType.ROAD.create(p, edgeId).getPlacementRule()
                .check(state.getBoard(), p, edgeId, PlacementContext.setupRoad(state.getSetupAnchorVertex()));
        state.getBoard().place(BuildingType.ROAD.create(p, edgeId));
        state.addLog(p.getName() + " places a road.");
        int step = state.getSetupStep() + 1;
        state.setSetupStep(step);
        state.setSetupAnchorVertex(-1);
        if (step == 2 * state.getPlayers().size()) {
            state.setActiveIndex(0);
            state.setTurnNumber(1);
            state.setPhase(TurnPhase.ROLL);
            state.addLog("Setup complete. Turn 1: " + state.getActivePlayer().getName() + " rolls the dice.");
        } else {
            state.setActiveIndex(state.setupSeat(step));
            state.setPhase(TurnPhase.SETUP_SETTLEMENT);
        }
        fireChanged();
    }

    // =============================================================================
    // Rolling, production and the robber
    // =============================================================================

    /** Rolls two dice for the active player. @return the total */
    public int rollDice() throws GameRuleException {
        requirePhase(TurnPhase.ROLL, "You have already rolled this turn.");
        return applyRoll(1 + random.nextInt(6), 1 + random.nextInt(6));
    }

    /** Rolls with given dice values (tests and demonstration tools). */
    public int rollDice(int die1, int die2) throws GameRuleException {
        requirePhase(TurnPhase.ROLL, "You have already rolled this turn.");
        if (die1 < 1 || die1 > 6 || die2 < 1 || die2 > 6) {
            throw new GameRuleException("Dice show 1 to 6.");
        }
        return applyRoll(die1, die2);
    }

    private int applyRoll(int die1, int die2) {
        Player p = state.getActivePlayer();
        state.setDice(die1, die2);
        int total = die1 + die2;
        state.addLog(p.getName() + " rolls " + die1 + " + " + die2 + " = " + total + ".");
        if (total == 7) {
            discardHalfHands();
            state.setPhaseAfterRobber(TurnPhase.ACTION);
            state.setPhase(TurnPhase.MOVE_ROBBER);
            state.addLog(p.getName() + " must move the robber.");
        } else {
            produce(total);
            state.setPhase(TurnPhase.ACTION);
        }
        fireChanged();
        return total;
    }

    /**
     * Every building next to a tile with the rolled number (and without the robber) produces.
     * If the bank cannot pay everybody for a resource, nobody gets that resource, unless only
     * one player is owed it; that player gets what is left.
     */
    void produce(int number) {
        Map<ResourceType, Map<Player, Integer>> owed = new EnumMap<>(ResourceType.class);
        Board board = state.getBoard();
        for (Building b : board.getBuildings()) {
            for (HexTile t : board.producingTilesAt(b.getLocation(), number)) {
                owed.computeIfAbsent(t.getTerrain().getResource(), k -> new LinkedHashMap<>())
                        .merge(b.getOwner(), b.getProduction(), Integer::sum);
            }
        }
        if (owed.isEmpty()) {
            state.addLog("Nobody produces anything.");
            return;
        }
        for (Map.Entry<ResourceType, Map<Player, Integer>> e : owed.entrySet()) {
            ResourceType type = e.getKey();
            Map<Player, Integer> perPlayer = e.getValue();
            int total = perPlayer.values().stream().mapToInt(Integer::intValue).sum();
            int bank = state.getBankCount(type);
            if (total > bank && perPlayer.size() > 1) {
                state.addLog("The bank has only " + bank + " " + type + " for " + total + " owed: nobody receives " + type + ".");
                continue;
            }
            for (Map.Entry<Player, Integer> pe : perPlayer.entrySet()) {
                int n = Math.min(pe.getValue(), bank);
                if (n > 0) {
                    pe.getKey().addResources(ResourceBundle.single(type, n));
                    state.addLog(pe.getKey().getName() + " receives " + n + " " + type + ".");
                }
            }
        }
    }

    private void discardHalfHands() {
        for (Player p : state.playersFrom(state.getActivePlayer())) {
            if (p.getHandSize() <= GameState.DISCARD_LIMIT) {
                continue;
            }
            int count = p.getHandSize() / 2;
            ResourceBundle chosen = agents.apply(p).chooseDiscard(state, p, count);
            if (chosen == null || chosen.total() != count || !p.canAfford(chosen)) {
                chosen = automaticDiscard(p, count);
                state.addLog(p.getName() + "'s discard choice was invalid; the cards were chosen automatically.");
            }
            p.removeResources(chosen);
            state.addLog(p.getName() + " has more than " + GameState.DISCARD_LIMIT + " cards and returns " + chosen + ".");
        }
    }

    /** Discards one card at a time from the most plentiful resource. */
    public static ResourceBundle automaticDiscard(Player p, int count) {
        Map<ResourceType, Integer> left = new EnumMap<>(p.getHand().asMap());
        ResourceBundle.Builder b = ResourceBundle.builder();
        for (int i = 0; i < count; i++) {
            ResourceType most = null;
            for (ResourceType t : ResourceType.values()) {
                if (most == null || left.getOrDefault(t, 0) > left.getOrDefault(most, 0)) {
                    most = t;
                }
            }
            left.merge(most, -1, Integer::sum);
            b.add(most, 1);
        }
        return b.build();
    }

    /**
     * Moves the robber and steals one random card.
     *
     * @param victim player to steal from; must be one of {@link #robberVictims} if there are any,
     *               and {@code null} if there are none
     */
    public void moveRobber(int hexId, Player victim) throws GameRuleException {
        requirePhase(TurnPhase.MOVE_ROBBER, "The robber can only be moved after a 7 or a Knight.");
        if (!Board.isTileId(hexId)) {
            throw new GameRuleException("Choose a tile for the robber.");
        }
        if (hexId == state.getBoard().getRobberHexId()) {
            throw new GameRuleException("The robber must move to a different tile.");
        }
        List<Player> victims = robberVictims(hexId);
        if (victim == null && !victims.isEmpty()) {
            throw new GameRuleException("Choose a player to steal from.");
        }
        if (victim != null && !victims.contains(victim)) {
            throw new GameRuleException(victim.getName() + " has no building on that tile or no cards to steal.");
        }
        Player p = state.getActivePlayer();
        state.getBoard().setRobberHexId(hexId);
        state.addLog(p.getName() + " moves the robber to " + state.getBoard().getTile(hexId) + ".");
        if (victim != null) {
            List<ResourceType> cards = new ArrayList<>();
            for (ResourceType t : ResourceType.values()) {
                for (int i = 0; i < victim.getCount(t); i++) {
                    cards.add(t);
                }
            }
            ResourceType stolen = cards.get(random.nextInt(cards.size()));
            victim.removeResources(ResourceBundle.single(stolen, 1));
            p.addResources(ResourceBundle.single(stolen, 1));
            state.addLog(p.getName() + " steals a card from " + victim.getName() + ".");
        }
        state.setPhase(state.getPhaseAfterRobber());
        fireChanged();
    }

    // =============================================================================
    // Building
    // =============================================================================

    /**
     * Checks a build without changing anything.
     *
     * @throws GameRuleException explaining why the build is not allowed
     */
    public void checkBuild(BuildingType type, int location) throws GameRuleException {
        if (state.getPhase() != TurnPhase.ACTION) {
            throw new GameRuleException(state.getPhase() == TurnPhase.ROLL ? "Roll the dice before building."
                    : "You cannot build now (" + state.getPhase() + ").");
        }
        Player p = state.getActivePlayer();
        if (piecesLeft(p, type) == 0) {
            throw new GameRuleException("You have no " + type.getDisplayName().toLowerCase() + " pieces left.");
        }
        Building piece = type.create(p, location);
        piece.getPlacementRule().check(state.getBoard(), p, location, PlacementContext.NORMAL);
        if (!isFree(type) && !p.canAfford(piece.getCost())) {
            throw new GameRuleException("A " + type.getDisplayName().toLowerCase() + " costs " + piece.getCost()
                    + ". You are missing " + p.getHand().missing(piece.getCost()) + ".");
        }
    }

    private boolean isFree(BuildingType type) {
        return type == BuildingType.ROAD && state.getFreeRoads() > 0;
    }

    public void build(BuildingType type, int location) throws GameRuleException {
        checkBuild(type, location);
        Player p = state.getActivePlayer();
        Building piece = type.create(p, location);
        boolean free = isFree(type);
        if (free) {
            state.setFreeRoads(state.getFreeRoads() - 1);
        } else {
            p.removeResources(piece.getCost());
        }
        state.getBoard().place(piece);
        state.addLog(p.getName() + " builds a " + type.getDisplayName().toLowerCase()
                + (free ? " (free)" : " for " + piece.getCost()) + ".");
        afterOwnAction();
    }

    // =============================================================================
    // Development cards
    // =============================================================================

    public DevelopmentCard buyDevelopmentCard() throws GameRuleException {
        requirePhase(TurnPhase.ACTION, "Roll the dice before buying.");
        Player p = state.getActivePlayer();
        if (state.getDevelopmentDeck().isEmpty()) {
            throw new GameRuleException("The development deck is empty.");
        }
        if (!p.canAfford(GameState.DEVELOPMENT_CARD_COST)) {
            throw new GameRuleException("A development card costs " + GameState.DEVELOPMENT_CARD_COST
                    + ". You are missing " + p.getHand().missing(GameState.DEVELOPMENT_CARD_COST) + ".");
        }
        p.removeResources(GameState.DEVELOPMENT_CARD_COST);
        DevelopmentCard card = state.drawDevelopmentCard();
        p.addDevelopmentCard(card, state.getTurnNumber());
        state.addLog(p.getName() + " buys a development card.");
        afterOwnAction();
        return card;
    }

    public void playDevelopmentCard(String cardId, DevCardChoice choice) throws GameRuleException {
        if (state.getPhase() != TurnPhase.ROLL && state.getPhase() != TurnPhase.ACTION) {
            throw new GameRuleException("Development cards can be played before or after rolling, not now.");
        }
        Player p = state.getActivePlayer();
        DevelopmentCard card = p.findDevelopmentCard(cardId)
                .orElseThrow(() -> new GameRuleException("You do not have that development card."));
        if (!card.isPlayable()) {
            throw new GameRuleException(card.getName() + " is a victory point card; it is never played.");
        }
        if (state.isDevelopmentCardPlayed()) {
            throw new GameRuleException("You have already played a development card this turn.");
        }
        if (p.getPurchaseTurn(cardId) == state.getTurnNumber()) {
            throw new GameRuleException("A development card cannot be played in the turn it was bought.");
        }
        card.validate(this, choice == null ? DevCardChoice.NONE : choice);
        p.markPlayed(card);
        state.setDevelopmentCardPlayed(true);
        card.play(this, choice == null ? DevCardChoice.NONE : choice);
        afterOwnAction();
    }

    // ----- GameContext (used by the cards) -----------------------------------

    @Override
    public int bankCount(ResourceType type) {
        return state.getBankCount(type);
    }

    @Override
    public void giveFromBank(Player player, ResourceType type, int count) {
        if (state.getBankCount(type) < count) {
            throw new IllegalStateException("The bank does not have " + count + " " + type);
        }
        player.addResources(ResourceBundle.single(type, count));
    }

    @Override
    public int collectFromOthers(Player player, ResourceType type) {
        int total = 0;
        for (Player other : state.getPlayers()) {
            int n = other.getCount(type);
            if (other != player && n > 0) {
                other.removeResources(ResourceBundle.single(type, n));
                player.addResources(ResourceBundle.single(type, n));
                total += n;
            }
        }
        return total;
    }

    @Override
    public void startRobberMove() {
        state.setPhaseAfterRobber(state.getPhase());
        state.setPhase(TurnPhase.MOVE_ROBBER);
    }

    @Override
    public void grantFreeRoads(int count) {
        state.setFreeRoads(count);
    }

    @Override
    public int placeableRoadCount() {
        Player p = state.getActivePlayer();
        int left = piecesLeft(p, BuildingType.ROAD);
        if (left == 0) {
            return 0;
        }
        for (int e = 0; e < Board.EDGE_COUNT; e++) {
            if (BuildingType.ROAD.create(p, e).getPlacementRule().allows(state.getBoard(), p, e, PlacementContext.NORMAL)) {
                return left;
            }
        }
        return 0;
    }

    @Override
    public void log(String message) {
        state.addLog(message);
    }

    // =============================================================================
    // Trading
    // =============================================================================

    /** Checks a trade offer without changing anything. */
    public void checkTrade(TradeOffer offer) throws GameRuleException {
        requirePhase(TurnPhase.ACTION, "Roll the dice before trading.");
        if (offer.proposer() != state.getActivePlayer()) {
            throw new GameRuleException("Only the active player can propose a trade.");
        }
        if (offer.partner() == offer.proposer() || !state.getPlayers().contains(offer.partner())) {
            throw new GameRuleException("Choose another player to trade with.");
        }
        if (offer.give().isEmpty() || offer.receive().isEmpty()) {
            throw new GameRuleException("Both sides of a trade must contain at least one card.");
        }
        if (offer.give().overlaps(offer.receive())) {
            throw new GameRuleException("The same resource cannot be on both sides of a trade.");
        }
        if (!offer.proposer().canAfford(offer.give())) {
            throw new GameRuleException("You do not have " + offer.give() + ".");
        }
        if (!offer.partner().canAfford(offer.receive())) {
            throw new GameRuleException(offer.partner().getName() + " does not have " + offer.receive() + ".");
        }
    }

    /**
     * Offers a trade to another player, whose agent accepts or declines.
     *
     * @return true if the trade was accepted and carried out
     */
    public boolean proposeTrade(TradeOffer offer) throws GameRuleException {
        checkTrade(offer);
        boolean accepted = agents.apply(offer.partner()).acceptTrade(state, offer);
        if (accepted) {
            offer.proposer().removeResources(offer.give());
            offer.partner().removeResources(offer.receive());
            offer.proposer().addResources(offer.receive());
            offer.partner().addResources(offer.give());
            state.addLog("Trade: " + offer.describe() + ".");
        } else {
            state.addLog(offer.partner().getName() + " declines " + offer.proposer().getName() + "'s trade offer.");
        }
        fireChanged();
        return accepted;
    }

    /** Checks a trade with the bank without changing anything. */
    public void checkBankTrade(ResourceType give, ResourceType receive) throws GameRuleException {
        requirePhase(TurnPhase.ACTION, "Roll the dice before trading.");
        if (give == null || receive == null) {
            throw new GameRuleException("Choose what to give and what to receive.");
        }
        if (give == receive) {
            throw new GameRuleException("Give and receive different resources.");
        }
        Player p = state.getActivePlayer();
        int rate = bankRate(give);
        if (p.getCount(give) < rate) {
            throw new GameRuleException("You need " + rate + " " + give + " for this trade (you have " + p.getCount(give) + ").");
        }
        if (state.getBankCount(receive) == 0) {
            throw new GameRuleException("The bank has no " + receive + " left.");
        }
    }

    /** Gives {@link #bankRate} cards of one resource to the bank for one card of another. */
    public void bankTrade(ResourceType give, ResourceType receive) throws GameRuleException {
        checkBankTrade(give, receive);
        Player p = state.getActivePlayer();
        int rate = bankRate(give);
        p.removeResources(ResourceBundle.single(give, rate));
        p.addResources(ResourceBundle.single(receive, 1));
        state.addLog(p.getName() + " trades " + rate + " " + give + " with the bank for 1 " + receive + ".");
        fireChanged();
    }

    // =============================================================================
    // End of turn and victory
    // =============================================================================

    public void endTurn() throws GameRuleException {
        if (state.getPhase() == TurnPhase.ROLL) {
            throw new GameRuleException("Roll the dice before ending your turn.");
        }
        requirePhase(TurnPhase.ACTION, "You cannot end your turn now (" + state.getPhase() + ").");
        state.setFreeRoads(0);
        state.setDevelopmentCardPlayed(false);
        state.setDice(0, 0);
        state.setActiveIndex((state.getActiveIndex() + 1) % state.getPlayers().size());
        state.setTurnNumber(state.getTurnNumber() + 1);
        state.setPhase(TurnPhase.ROLL);
        state.addLog("Turn " + state.getTurnNumber() + ": " + state.getActivePlayer().getName() + ".");
        checkVictory();
        fireChanged();
    }

    private void afterOwnAction() {
        AwardResolver.update(state);
        checkVictory();
        fireChanged();
    }

    /** The active player wins as soon as they have 10 points (hidden cards included) on their turn. */
    private void checkVictory() {
        if (state.isGameOver() || state.getPhase().isSetup()) {
            return;
        }
        Player p = state.getActivePlayer();
        int vp = state.getTotalVictoryPoints(p);
        if (vp >= GameState.WINNING_POINTS) {
            state.setWinner(p);
            state.setPhase(TurnPhase.GAME_OVER);
            state.addLog(p.getName() + " has " + vp + " victory points and wins the game!");
        }
    }

    private void requirePhase(TurnPhase required, String otherwise) throws GameRuleException {
        if (state.isGameOver()) {
            throw new GameRuleException("The game is over. Start a new game to play again.");
        }
        if (state.getPhase() != required) {
            throw new GameRuleException(otherwise);
        }
    }
}
