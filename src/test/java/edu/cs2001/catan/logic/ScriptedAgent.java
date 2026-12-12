package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerAgent;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.TradeOffer;

import java.util.ArrayList;
import java.util.List;

/** Test agent with fixed answers that records what it was asked. */
public final class ScriptedAgent implements PlayerAgent {

    public boolean acceptTrades;
    /** Discard to return; {@code null} means "choose automatically". */
    public ResourceBundle discard;
    public final List<String> calls = new ArrayList<>();

    @Override
    public ResourceBundle chooseDiscard(GameState state, Player player, int count) {
        calls.add("discard " + player.getName() + " " + count);
        return discard != null ? discard : GameEngine.automaticDiscard(player, count);
    }

    @Override
    public boolean acceptTrade(GameState state, TradeOffer offer) {
        calls.add("trade " + offer.partner().getName());
        return acceptTrades;
    }
}
