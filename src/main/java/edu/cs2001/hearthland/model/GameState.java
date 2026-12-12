package edu.cs2001.hearthland.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Complete state of one game: players, all card piles, the market, special-point holders and
 * turn bookkeeping. Every card of the game is in exactly one place at any time (checked by
 * {@code StateValidator}). Collections are only exposed read-only; changes go through
 * validated methods.
 */
public final class GameState {

    public static final int MIN_PLAYERS = 3;
    public static final int MAX_PLAYERS = 4;
    public static final int MARKET_SIZE = 5;
    public static final int WINNING_POINTS = 7;
    public static final int MAX_LOG_ENTRIES = 500;

    private final List<Player> players;
    private final MetropolisSide metropolisSide;

    private final Deck<ResourceCard> resourceDeck = new Deck<>("Resource deck");
    private final Deck<ResourceCard> resourceDiscard = new Deck<>("Resource discard");
    private final Deck<BuildingCard> buildingDeck = new Deck<>("Building deck");
    private final List<BuildingCard> market = new ArrayList<>();
    private final List<Metropolis> metropolisSupply = new ArrayList<>();
    private final Deck<EventCard> eventDeck = new Deck<>("Event deck");
    private final Deck<EventCard> eventDiscard = new Deck<>("Event discard");
    /** Starting cards not used with fewer than 4 players. */
    private final List<BuildingCard> box = new ArrayList<>();
    private final EnumMap<Award, String> awardHolders = new EnumMap<>(Award.class);
    private final List<String> log = new ArrayList<>();

    private int activeIndex;
    private int turnNumber = 1;
    private TurnPhase phase = TurnPhase.PRODUCTION;
    private boolean tradeUsed;
    private boolean exchangeUsed;
    private String winnerId;

    public GameState(List<Player> players, MetropolisSide metropolisSide) {
        Objects.requireNonNull(players, "players");
        if (players.size() < MIN_PLAYERS || players.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException("The game needs " + MIN_PLAYERS + " to " + MAX_PLAYERS
                    + " players, got " + players.size() + ".");
        }
        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Player p : players) {
            if (!ids.add(p.getId())) {
                throw new IllegalArgumentException("Duplicate player id " + p.getId());
            }
            if (!names.add(p.getName().toLowerCase(java.util.Locale.ROOT))) {
                throw new IllegalArgumentException("Duplicate player name '" + p.getName() + "'.");
            }
        }
        this.players = List.copyOf(players);
        this.metropolisSide = Objects.requireNonNull(metropolisSide);
    }

    // ----- players -------------------------------------------------------------------

    public List<Player> getPlayers() {
        return players;
    }

    public Player getPlayer(String id) {
        for (Player p : players) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Unknown player id " + id);
    }

    public Optional<Player> findPlayer(String id) {
        return players.stream().filter(p -> p.getId().equals(id)).findFirst();
    }

    public int getActiveIndex() {
        return activeIndex;
    }

    public Player getActivePlayer() {
        return players.get(activeIndex);
    }

    public void setActiveIndex(int index) {
        if (index < 0 || index >= players.size()) {
            throw new IllegalArgumentException("Active index out of range: " + index);
        }
        this.activeIndex = index;
    }

    /** Players in clockwise order starting with the active player. */
    public List<Player> getPlayersFromActive() {
        List<Player> order = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            order.add(players.get((activeIndex + i) % players.size()));
        }
        return order;
    }

    /** Visible building points plus 2 for each special card held. */
    public int getVictoryPoints(Player player) {
        int vp = player.getTableau().getBuildingPoints();
        for (Award a : Award.values()) {
            if (player.getId().equals(awardHolders.get(a))) {
                vp += Award.POINTS;
            }
        }
        return vp;
    }

    public long getHumanCount() {
        return players.stream().filter(Player::isHuman).count();
    }

    // ----- awards --------------------------------------------------------------------

    public Optional<Player> getAwardHolder(Award award) {
        String id = awardHolders.get(award);
        return id == null ? Optional.empty() : findPlayer(id);
    }

    public boolean holdsAward(Player player, Award award) {
        return player.getId().equals(awardHolders.get(award));
    }

    public boolean holdsAnyAward(Player player) {
        return awardHolders.containsValue(player.getId());
    }

    public void setAwardHolder(Award award, Player player) {
        if (player == null) {
            awardHolders.remove(award);
        } else {
            getPlayer(player.getId()); // validates membership
            awardHolders.put(award, player.getId());
        }
    }

    // ----- piles ---------------------------------------------------------------------

    public Deck<ResourceCard> getResourceDeck() {
        return resourceDeck;
    }

    public Deck<ResourceCard> getResourceDiscard() {
        return resourceDiscard;
    }

    public Deck<BuildingCard> getBuildingDeck() {
        return buildingDeck;
    }

    public Deck<EventCard> getEventDeck() {
        return eventDeck;
    }

    public Deck<EventCard> getEventDiscard() {
        return eventDiscard;
    }

    public List<BuildingCard> getMarket() {
        return Collections.unmodifiableList(market);
    }

    public void addToMarket(BuildingCard card) {
        if (market.size() >= MARKET_SIZE) {
            throw new IllegalStateException("The market already has " + MARKET_SIZE + " cards");
        }
        if (card.isStartingCard()) {
            throw new IllegalArgumentException("Starting cards cannot be in the market");
        }
        if (card.getType() == BuildingType.METROPOLIS) {
            throw new IllegalArgumentException("Metropolises are not part of the market");
        }
        market.add(card);
    }

    public Optional<BuildingCard> findInMarket(String cardId) {
        return market.stream().filter(c -> c.getId().equals(cardId)).findFirst();
    }

    public void removeFromMarket(BuildingCard card) {
        if (!market.remove(card)) {
            throw new IllegalArgumentException(card + " is not in the market");
        }
    }

    public List<BuildingCard> clearMarket() {
        List<BuildingCard> all = new ArrayList<>(market);
        market.clear();
        return all;
    }

    public List<Metropolis> getMetropolisSupply() {
        return Collections.unmodifiableList(metropolisSupply);
    }

    public void addToMetropolisSupply(Metropolis m) {
        metropolisSupply.add(Objects.requireNonNull(m));
    }

    public Optional<Metropolis> findInMetropolisSupply(String cardId) {
        return metropolisSupply.stream().filter(c -> c.getId().equals(cardId)).findFirst();
    }

    public void removeFromMetropolisSupply(Metropolis m) {
        if (!metropolisSupply.remove(m)) {
            throw new IllegalArgumentException(m + " is not in the metropolis supply");
        }
    }

    public List<BuildingCard> getBox() {
        return Collections.unmodifiableList(box);
    }

    public void addToBox(BuildingCard card) {
        if (!card.isStartingCard()) {
            throw new IllegalArgumentException("Only unused starting cards go back to the box");
        }
        box.add(card);
    }

    public MetropolisSide getMetropolisSide() {
        return metropolisSide;
    }

    // ----- turn bookkeeping ----------------------------------------------------------

    public int getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(int turnNumber) {
        if (turnNumber < 1) {
            throw new IllegalArgumentException("Turn number must be at least 1");
        }
        this.turnNumber = turnNumber;
    }

    public TurnPhase getPhase() {
        return phase;
    }

    public void setPhase(TurnPhase phase) {
        this.phase = Objects.requireNonNull(phase);
    }

    public boolean isTradeUsed() {
        return tradeUsed;
    }

    public void setTradeUsed(boolean tradeUsed) {
        this.tradeUsed = tradeUsed;
    }

    public boolean isExchangeUsed() {
        return exchangeUsed;
    }

    public void setExchangeUsed(boolean exchangeUsed) {
        this.exchangeUsed = exchangeUsed;
    }

    public Optional<Player> getWinner() {
        return winnerId == null ? Optional.empty() : findPlayer(winnerId);
    }

    public void setWinner(Player winner) {
        this.winnerId = winner == null ? null : getPlayer(winner.getId()).getId();
    }

    public boolean isGameOver() {
        return phase == TurnPhase.GAME_OVER;
    }

    // ----- log -----------------------------------------------------------------------

    public List<String> getLog() {
        return Collections.unmodifiableList(log);
    }

    public void addLog(String message) {
        log.add(Objects.requireNonNull(message));
        while (log.size() > MAX_LOG_ENTRIES) {
            log.remove(0);
        }
    }
}
