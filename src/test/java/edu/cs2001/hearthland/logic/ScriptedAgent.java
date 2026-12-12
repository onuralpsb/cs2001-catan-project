package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.CharityGift;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerAgent;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.TradeOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Test agent with configurable answers that records what it was asked. */
final class ScriptedAgent implements PlayerAgent {

    boolean acceptTrades = true;
    Function<Player, ResourceBundle> discards;
    Function<Player, CharityGift> gifts;
    final List<String> calls = new ArrayList<>();

    @Override
    public ResourceBundle chooseDiscards(Player self, int count, GameState state) {
        calls.add("discard:" + self.getName() + ":" + count);
        return discards == null ? ResourceChoices.discardFromLargestPiles(self, count) : discards.apply(self);
    }

    @Override
    public CharityGift chooseCharityGift(Player self, List<Player> recipients, GameState state) {
        calls.add("charity:" + self.getName() + ":" + recipients.size());
        return gifts == null ? ResourceChoices.defaultGift(self, recipients, state) : gifts.apply(self);
    }

    @Override
    public boolean respondToTrade(Player self, Player proposer, TradeOffer offer, GameState state) {
        calls.add("trade:" + self.getName());
        return acceptTrades;
    }
}
