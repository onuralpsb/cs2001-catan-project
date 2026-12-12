package edu.cs2001.catan.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The complete state of one game: players, board, development deck, turn and phase, awards,
 * winner and the game log. It holds data and simple queries; every rule is enforced by the
 * engine, which is the only class that calls the setters during play.
 */
public final class GameState {

    public static final int WINNING_POINTS = 10;
    /** A player holding more cards than this discards half when a 7 is rolled. */
    public static final int DISCARD_LIMIT = 7;
    public static final int DEVELOPMENT_DECK_SIZE = 25;
    public static final ResourceBundle DEVELOPMENT_CARD_COST =
            ResourceBundle.of(ResourceType.WOOL, 1, ResourceType.GRAIN, 1, ResourceType.ORE, 1);
    private static final int MAX_LOG_LINES = 500;

    private final List<Player> players;
    private final Board board;
    private final List<DevelopmentCard> developmentDeck;
    private final String mapDescription;
    private TurnPhase phase = TurnPhase.SETUP_SETTLEMENT;
    private TurnPhase phaseAfterRobber = TurnPhase.ACTION;
    private int activeIndex;
    private int turnNumber;
    private int setupStep;
    private int setupAnchorVertex = -1;
    private int die1;
    private int die2;
    private boolean developmentCardPlayed;
    private int freeRoads;
    private final EnumMap<Award, Player> awards = new EnumMap<>(Award.class);
    private Player winner;
    private final List<String> log = new ArrayList<>();

    public GameState(List<Player> players, Board board, List<DevelopmentCard> developmentDeck, String mapDescription) {
        if (players.size() < 3 || players.size() > 4) {
            throw new IllegalArgumentException("A game needs 3 or 4 players");
        }
        this.players = List.copyOf(players);
        this.board = Objects.requireNonNull(board);
        this.developmentDeck = new ArrayList<>(developmentDeck);
        this.mapDescription = Objects.requireNonNull(mapDescription);
    }

    // =============================================================================
    // Players and board
    // =============================================================================

    public List<Player> getPlayers() {
        return players;
    }

    public Player getPlayer(String id) {
        return players.stream().filter(p -> p.getId().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown player " + id));
    }

    public Board getBoard() {
        return board;
    }

    public String getMapDescription() {
        return mapDescription;
    }

    public int getHumanCount() {
        return (int) players.stream().filter(Player::isHuman).count();
    }

    public Player getActivePlayer() {
        return players.get(activeIndex);
    }

    public int getActiveIndex() {
        return activeIndex;
    }

    public void setActiveIndex(int index) {
        if (index < 0 || index >= players.size()) {
            throw new IllegalArgumentException("No seat " + index);
        }
        this.activeIndex = index;
    }

    /** Players in turn order starting with {@code first}. */
    public List<Player> playersFrom(Player first) {
        int start = players.indexOf(first);
        List<Player> order = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            order.add(players.get((start + i) % players.size()));
        }
        return order;
    }

    // =============================================================================
    // Bank and development deck
    // =============================================================================

    /** Cards of {@code type} in the bank: all 19 minus those in hands. */
    public int getBankCount(ResourceType type) {
        int inHands = players.stream().mapToInt(p -> p.getCount(type)).sum();
        return ResourceType.BANK_COPIES - inHands;
    }

    /** The development deck, top card first (read-only). */
    public List<DevelopmentCard> getDevelopmentDeck() {
        return Collections.unmodifiableList(developmentDeck);
    }

    public DevelopmentCard drawDevelopmentCard() {
        if (developmentDeck.isEmpty()) {
            throw new IllegalStateException("The development deck is empty");
        }
        return developmentDeck.remove(0);
    }

    // =============================================================================
    // Turn and phase
    // =============================================================================

    public TurnPhase getPhase() {
        return phase;
    }

    public void setPhase(TurnPhase phase) {
        this.phase = Objects.requireNonNull(phase);
    }

    /** Phase to return to after the robber has moved (ACTION after a 7, ROLL for a knight before rolling). */
    public TurnPhase getPhaseAfterRobber() {
        return phaseAfterRobber;
    }

    public void setPhaseAfterRobber(TurnPhase phase) {
        this.phaseAfterRobber = Objects.requireNonNull(phase);
    }

    /** 0 during setup, then 1, 2, ... (one number per player turn). */
    public int getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(int turnNumber) {
        if (turnNumber < 0) {
            throw new IllegalArgumentException("Turn number must not be negative");
        }
        this.turnNumber = turnNumber;
    }

    /** Index of the current setup placement: 0 .. 2n-1 (snake order). */
    public int getSetupStep() {
        return setupStep;
    }

    public void setSetupStep(int setupStep) {
        if (setupStep < 0 || setupStep > 2 * players.size()) {
            throw new IllegalArgumentException("Invalid setup step " + setupStep);
        }
        this.setupStep = setupStep;
    }

    /** Seat that places in setup step {@code step}: 0,1,..,n-1, then n-1,..,0. */
    public int setupSeat(int step) {
        int n = players.size();
        return step < n ? step : 2 * n - 1 - step;
    }

    /** True in the second setup round, in which the settlement yields starting resources. */
    public boolean isSecondSetupRound() {
        return setupStep >= players.size();
    }

    public int getSetupAnchorVertex() {
        return setupAnchorVertex;
    }

    public void setSetupAnchorVertex(int vertexId) {
        this.setupAnchorVertex = vertexId;
    }

    /** The two dice of this turn's roll; 0 and 0 before rolling. */
    public int getDie1() {
        return die1;
    }

    public int getDie2() {
        return die2;
    }

    public int getRollTotal() {
        return die1 + die2;
    }

    public void setDice(int die1, int die2) {
        if (!(die1 == 0 && die2 == 0) && (die1 < 1 || die1 > 6 || die2 < 1 || die2 > 6)) {
            throw new IllegalArgumentException("Dice must show 1-6");
        }
        this.die1 = die1;
        this.die2 = die2;
    }

    public boolean isDevelopmentCardPlayed() {
        return developmentCardPlayed;
    }

    public void setDevelopmentCardPlayed(boolean played) {
        this.developmentCardPlayed = played;
    }

    /** Roads the active player may still build for free (Road Builders). */
    public int getFreeRoads() {
        return freeRoads;
    }

    public void setFreeRoads(int freeRoads) {
        if (freeRoads < 0 || freeRoads > RoadBuildersCard.FREE_ROADS) {
            throw new IllegalArgumentException("Free roads must be 0-" + RoadBuildersCard.FREE_ROADS);
        }
        this.freeRoads = freeRoads;
    }

    // =============================================================================
    // Points, awards and the winner
    // =============================================================================

    public Optional<Player> getAwardHolder(Award award) {
        return Optional.ofNullable(awards.get(award));
    }

    public boolean holdsAward(Player p, Award award) {
        return awards.get(award) == p;
    }

    public void setAwardHolder(Award award, Player holder) {
        if (holder == null) {
            awards.remove(award);
        } else {
            awards.put(award, holder);
        }
    }

    /** Points everybody can see: buildings and awards. */
    public int getPublicVictoryPoints(Player p) {
        int vp = 0;
        for (Building b : board.getBuildingsOf(p)) {
            vp += b.getVictoryPoints();
        }
        for (Award a : Award.values()) {
            if (holdsAward(p, a)) {
                vp += Award.POINTS;
            }
        }
        return vp;
    }

    /** Public points plus hidden victory-point cards. */
    public int getTotalVictoryPoints(Player p) {
        return getPublicVictoryPoints(p) + p.getHiddenVictoryPoints();
    }

    public Optional<Player> getWinner() {
        return Optional.ofNullable(winner);
    }

    public void setWinner(Player winner) {
        this.winner = winner;
    }

    public boolean isGameOver() {
        return phase == TurnPhase.GAME_OVER;
    }

    // =============================================================================
    // Log
    // =============================================================================

    public List<String> getLog() {
        return Collections.unmodifiableList(log);
    }

    public void addLog(String line) {
        log.add(line);
        if (log.size() > MAX_LOG_LINES) {
            log.remove(0);
        }
    }
}
