package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.GameContext;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerAgent;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.TradeOffer;
import edu.cs2001.hearthland.model.TurnPhase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Business logic of a running game. All player actions go through this class:
 * {@link #produceResources()}, {@link #build(BuildRequest)}, {@link #proposeTrade(TradeOffer)}
 * and {@link #endTurn()}.
 * <p>
 * Every action is validated completely before anything is changed, so a rejected action
 * (a {@link GameRuleException}) never leaves the state partially updated.
 * The GUI only calls these methods; it contains no rule logic.
 */
public final class GameEngine implements GameContext {

    private final GameState state;
    private final Random random;
    private final Function<Player, PlayerAgent> agents;
    private final List<GameListener> listeners = new CopyOnWriteArrayList<>();

    public GameEngine(GameState state, Random random, Function<Player, PlayerAgent> agents) {
        this.state = Objects.requireNonNull(state, "state");
        this.random = Objects.requireNonNull(random, "random");
        this.agents = Objects.requireNonNull(agents, "agents");
    }

    public void addListener(GameListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public void removeListener(GameListener listener) {
        listeners.remove(listener);
    }

    private void fireChanged() {
        for (GameListener l : listeners) {
            l.gameChanged(state);
        }
    }

    @Override
    public GameState getState() {
        return state;
    }

    // =============================================================================
    // Phase 1: resource production
    // =============================================================================

    /**
     * Every player draws 1 resource, starting with the active player; the active player also
     * draws the production bonus of their visible Cities and Metropolises.
     */
    public void produceResources() throws GameRuleException {
        requireNotOver();
        if (state.getPhase() != TurnPhase.PRODUCTION) {
            throw new GameRuleException("Resources have already been produced this turn.");
        }
        Player active = state.getActivePlayer();
        for (Player p : state.getPlayersFromActive()) {
            int wanted = 1;
            if (p == active) {
                wanted += p.getTableau().getProductionBonus();
            }
            int drawn = drawResources(p, wanted);
            log("Production: " + p.getName() + " draws " + drawn + " resource card(s)"
                    + (p == active && wanted > 1 ? " (incl. " + (wanted - 1) + " from Cities/Metropolises)" : "") + ".");
        }
        state.setPhase(TurnPhase.ACTION);
        fireChanged();
    }

    // =============================================================================
    // Phase 2: building
    // =============================================================================

    /** Number of identical cards needed for the road exchange: 4,3,2,1 for 1,2,3,4+ roads. */
    public static int exchangeRate(int roads) {
        if (roads <= 0) {
            return 0;
        }
        return Math.max(1, 5 - roads);
    }

    public int getExchangeRate(Player player) {
        return exchangeRate(player.getTableau().getRoadCount());
    }

    /**
     * Validates a build request without changing anything.
     *
     * @return the plan that {@link #build} would apply
     * @throws GameRuleException with the reason if the build is not allowed
     */
    public BuildPlan previewBuild(BuildRequest request) throws GameRuleException {
        requireNotOver();
        if (state.getPhase() != TurnPhase.ACTION) {
            throw new GameRuleException("Collect your resources (production phase) before building.");
        }
        Player player = state.getActivePlayer();
        BuildingCard card = findBuildableCard(request.cardId());

        String site = card.getBuildRule().resolveTarget(player.getTableau(), request.targetSiteId());

        ResourceBundle cost = card.getCost();
        ResourceBundle hand = player.getResources();
        ResourceExchange ex = request.exchange();
        if (ex == null) {
            if (!hand.containsAll(cost)) {
                throw new GameRuleException("Not enough resources to build a " + card.getType()
                        + ". Cost: " + cost + ". Missing: " + hand.missing(cost) + ".");
            }
            return new BuildPlan(card, site, null, cost);
        }
        return new BuildPlan(card, site, ex, validateExchange(player, cost, ex));
    }

    /** @return every resource that leaves the hand when the exchange is used */
    private ResourceBundle validateExchange(Player player, ResourceBundle cost, ResourceExchange ex)
            throws GameRuleException {
        int rate = getExchangeRate(player);
        if (rate == 0) {
            throw new GameRuleException("You need at least one Road to use the road exchange.");
        }
        if (state.isExchangeUsed()) {
            throw new GameRuleException("The road exchange can be used only once per turn.");
        }
        if (ex.give() == ex.receive()) {
            throw new GameRuleException("The exchange must pay for a different resource type.");
        }
        ResourceBundle hand = player.getResources();
        if (cost.get(ex.receive()) == 0) {
            throw new GameRuleException(ex.receive() + " is not part of this building's cost.");
        }
        if (hand.get(ex.receive()) >= cost.get(ex.receive())) {
            throw new GameRuleException("You already have enough " + ex.receive()
                    + "; the exchange may only pay for a resource you are missing.");
        }
        int neededGive = rate + cost.get(ex.give());
        if (hand.get(ex.give()) < neededGive) {
            throw new GameRuleException("The exchange needs " + rate + " identical " + ex.give()
                    + " card(s)" + (cost.get(ex.give()) > 0 ? " in addition to the " + cost.get(ex.give())
                    + " in the cost" : "") + "; you have " + hand.get(ex.give()) + ".");
        }
        ResourceBundle exchanged = ResourceBundle.single(ex.give(), rate);
        ResourceBundle effective = hand.minus(exchanged).plus(ResourceBundle.single(ex.receive(), 1));
        if (!effective.containsAll(cost)) {
            throw new GameRuleException("Even with the exchange you are missing " + effective.missing(cost) + ".");
        }
        return cost.minus(ResourceBundle.single(ex.receive(), 1)).plus(exchanged);
    }

    private BuildingCard findBuildableCard(String cardId) throws GameRuleException {
        Optional<BuildingCard> inMarket = state.findInMarket(cardId);
        if (inMarket.isPresent()) {
            return inMarket.get();
        }
        Optional<Metropolis> metro = state.findInMetropolisSupply(cardId);
        if (metro.isPresent()) {
            return metro.get();
        }
        if (state.getMetropolisSupply().isEmpty() && cardId.startsWith("M-")) {
            throw new GameRuleException("All metropolis cards have been built.");
        }
        throw new GameRuleException("That card is not available in the market.");
    }

    /**
     * Builds a card: pays the cost, places the card, resolves its "when built" effect
     * (e.g. Settlement reveals an event), updates the special cards, refills the market and
     * checks for victory.
     */
    public BuildPlan build(BuildRequest request) throws GameRuleException {
        BuildPlan plan = previewBuild(request);
        Player player = state.getActivePlayer();
        BuildingCard card = plan.card();

        // --- everything validated: apply ---
        for (ResourceCard c : player.removeResources(plan.discarded())) {
            state.getResourceDiscard().addToBottom(c);
        }
        if (card instanceof Metropolis m) {
            state.removeFromMetropolisSupply(m);
        } else {
            state.removeFromMarket(card);
        }
        card.placeInto(player.getTableau(), plan.targetSiteId());
        if (plan.exchange() != null) {
            state.setExchangeUsed(true);
            log(player.getName() + " uses the road exchange (" + getExchangeRate(player) + ":1, "
                    + plan.exchange() + ").");
        }
        log(player.getName() + " builds a " + card.getName() + " for " + plan.discarded() + ".");

        card.onBuilt(this, player);            // polymorphic "when built" effect
        updateAwards();
        MarketRules.refill(state, random, this::log);
        checkVictory();
        fireChanged();
        return plan;
    }

    /** Ids of all cards the active player could build right now without the road exchange. */
    public List<String> getAffordableCardIds() {
        List<String> ids = new ArrayList<>();
        if (state.getPhase() != TurnPhase.ACTION) {
            return ids;
        }
        List<BuildingCard> candidates = new ArrayList<>(state.getMarket());
        candidates.addAll(state.getMetropolisSupply());
        for (BuildingCard c : candidates) {
            try {
                previewBuild(new BuildRequest(c.getId(), firstEligibleSite(c), null));
                ids.add(c.getId());
            } catch (GameRuleException e) {
                // not affordable or not placeable
            }
        }
        return ids;
    }

    private String firstEligibleSite(BuildingCard c) {
        var sites = c.getBuildRule().eligibleSites(state.getActivePlayer().getTableau());
        return sites.isEmpty() ? null : sites.get(0).getId();
    }

    // =============================================================================
    // Phase 2: trading
    // =============================================================================

    /** Validates a trade offer without asking the partner. */
    public void validateTrade(TradeOffer offer) throws GameRuleException {
        requireNotOver();
        if (state.getPhase() != TurnPhase.ACTION) {
            throw new GameRuleException("Collect your resources (production phase) before trading.");
        }
        if (state.isTradeUsed()) {
            throw new GameRuleException("You can trade only once per turn.");
        }
        Player active = state.getActivePlayer();
        Optional<Player> partnerOpt = state.findPlayer(offer.partnerId());
        if (partnerOpt.isEmpty()) {
            throw new GameRuleException("Choose a trading partner.");
        }
        Player partner = partnerOpt.get();
        if (partner == active) {
            throw new GameRuleException("You cannot trade with yourself.");
        }
        if (offer.give().isEmpty() || offer.receive().isEmpty()) {
            throw new GameRuleException("Both sides of a trade must contain at least one resource card.");
        }
        if (offer.give().overlaps(offer.receive())) {
            throw new GameRuleException("A resource type cannot be on both sides of the trade.");
        }
        if (!active.getResources().containsAll(offer.give())) {
            throw new GameRuleException("You do not have " + offer.give() + ". Missing: "
                    + active.getResources().missing(offer.give()) + ".");
        }
    }

    /**
     * Proposes a trade to another player. The partner's agent decides; if accepted the cards are
     * exchanged and the partner draws 1 face-down resource card. A declined offer does not use
     * up the trade for this turn.
     *
     * @return {@code true} if the trade happened
     */
    public boolean proposeTrade(TradeOffer offer) throws GameRuleException {
        validateTrade(offer);
        Player active = state.getActivePlayer();
        Player partner = state.getPlayer(offer.partnerId());
        boolean accepted = getAgent(partner).respondToTrade(partner, active, offer, state);
        if (!accepted) {
            log(partner.getName() + " declines the trade offered by " + active.getName() + ".");
            fireChanged();
            return false;
        }
        if (!partner.getResources().containsAll(offer.receive())) {
            log(partner.getName() + " cannot provide " + offer.receive() + "; no trade.");
            fireChanged();
            throw new GameRuleException(partner.getName() + " does not have " + offer.receive() + ".");
        }
        for (ResourceCard c : active.removeResources(offer.give())) {
            partner.addToHand(c);
        }
        for (ResourceCard c : partner.removeResources(offer.receive())) {
            active.addToHand(c);
        }
        state.setTradeUsed(true);
        log(active.getName() + " trades " + offer.give() + " with " + partner.getName()
                + " for " + offer.receive() + ".");
        int drawn = drawResources(partner, 1);
        log(partner.getName() + " draws " + drawn + " resource card for trading.");
        fireChanged();
        return true;
    }

    // =============================================================================
    // End of turn
    // =============================================================================

    public void endTurn() throws GameRuleException {
        requireNotOver();
        if (state.getPhase() == TurnPhase.PRODUCTION) {
            throw new GameRuleException("Collect your resources before ending the turn.");
        }
        int next = (state.getActiveIndex() + 1) % state.getPlayers().size();
        state.setActiveIndex(next);
        state.setTurnNumber(state.getTurnNumber() + 1);
        state.setTradeUsed(false);
        state.setExchangeUsed(false);
        state.setPhase(TurnPhase.PRODUCTION);
        log("Turn " + state.getTurnNumber() + ": " + state.getActivePlayer().getName() + ".");
        checkVictory();
        fireChanged();
    }

    private void checkVictory() {
        Player active = state.getActivePlayer();
        int vp = state.getVictoryPoints(active);
        if (vp >= GameState.WINNING_POINTS && !state.isGameOver()) {
            state.setPhase(TurnPhase.GAME_OVER);
            state.setWinner(active);
            log(active.getName() + " reaches " + vp + " victory points and wins the game!");
        }
    }

    private void requireNotOver() throws GameRuleException {
        if (state.isGameOver()) {
            throw new GameRuleException("The game is over. Start a new game to play again.");
        }
    }

    // =============================================================================
    // GameContext (used by card effects)
    // =============================================================================

    @Override
    public Player getActivePlayer() {
        return state.getActivePlayer();
    }

    @Override
    public List<Player> getPlayersFromActive() {
        return state.getPlayersFromActive();
    }

    @Override
    public int drawResources(Player player, int count) {
        int drawn = 0;
        for (int i = 0; i < count; i++) {
            if (state.getResourceDeck().isEmpty()) {
                if (state.getResourceDiscard().isEmpty()) {
                    log("No resource cards are left to draw.");
                    break;
                }
                state.getResourceDeck().addAllToBottom(state.getResourceDiscard().takeAll());
                state.getResourceDeck().shuffle(random);
                log("The resource discard pile is shuffled into a new resource deck.");
            }
            player.addToHand(state.getResourceDeck().draw());
            drawn++;
        }
        return drawn;
    }

    @Override
    public void discardResources(Player player, ResourceBundle resources) {
        for (ResourceCard c : player.removeResources(resources)) {
            state.getResourceDiscard().addToBottom(c);
        }
    }

    @Override
    public void giveResource(Player from, Player to, ResourceType type) {
        for (ResourceCard c : from.removeResources(ResourceBundle.single(type, 1))) {
            to.addToHand(c);
        }
    }

    @Override
    public int getVictoryPoints(Player player) {
        return state.getVictoryPoints(player);
    }

    @Override
    public PlayerAgent getAgent(Player player) {
        return Objects.requireNonNull(agents.apply(player), "No agent for " + player.getName());
    }

    @Override
    public void drawAndResolveEvent(Player builder) {
        if (state.getEventDeck().isEmpty()) {
            reshuffleEventCards();
        }
        EventCard event = state.getEventDeck().draw();
        state.getEventDiscard().addToBottom(event);
        log("Event revealed: " + event.getName() + " — " + event.getRulesText());
        event.getEffect().resolve(this);      // polymorphic event effect
    }

    @Override
    public void reshuffleEventCards() {
        state.getEventDeck().addAllToBottom(state.getEventDiscard().takeAll());
        state.getEventDeck().shuffle(random);
    }

    @Override
    public void updateAwards() {
        for (Award award : Award.values()) {
            Optional<Player> before = state.getAwardHolder(award);
            Optional<Player> after = AwardResolver.determineHolder(state, award);
            if (!before.equals(after)) {
                state.setAwardHolder(award, after.orElse(null));
                after.ifPresent(p -> log(p.getName() + " takes " + award + " (" + award.countFor(p) + " "
                        + award.getUnit() + ", +" + Award.POINTS + " victory points)."));
            }
        }
    }

    @Override
    public void log(String message) {
        state.addLog(message);
    }

    /** Convenience for the GUI: can the active player still build a metropolis at all? */
    public boolean isMetropolisChoiceRequired() {
        return state.getMetropolisSide() == MetropolisSide.B && state.getMetropolisSupply().size() > 1;
    }

    /** Number of visible buildings of a type for the active player (GUI helper). */
    public int countActiveVisible(BuildingType type) {
        return state.getActivePlayer().getTableau().countVisible(type);
    }
}
