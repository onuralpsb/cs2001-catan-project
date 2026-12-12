package edu.cs2001.hearthland.model;

import java.util.Objects;

/**
 * Trade proposed by the active player to one other player. Card counts do not have to be
 * equal (1:1 is not required).
 *
 * @param partnerId id of the player who is asked to trade
 * @param give      resources the active player gives
 * @param receive   resources the active player receives from the partner
 */
public record TradeOffer(String partnerId, ResourceBundle give, ResourceBundle receive) {

    public TradeOffer {
        Objects.requireNonNull(partnerId, "partnerId");
        Objects.requireNonNull(give, "give");
        Objects.requireNonNull(receive, "receive");
    }

    @Override
    public String toString() {
        return "give " + give + " for " + receive;
    }
}
