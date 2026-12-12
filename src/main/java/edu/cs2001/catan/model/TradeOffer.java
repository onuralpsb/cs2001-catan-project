package edu.cs2001.catan.model;

import java.util.Objects;

/**
 * A trade proposed by the active player to one other player.
 *
 * @param proposer the active player
 * @param partner  the player who accepts or declines
 * @param give     cards the proposer gives
 * @param receive  cards the proposer receives
 */
public record TradeOffer(Player proposer, Player partner, ResourceBundle give, ResourceBundle receive) {

    public TradeOffer {
        Objects.requireNonNull(proposer);
        Objects.requireNonNull(partner);
        Objects.requireNonNull(give);
        Objects.requireNonNull(receive);
    }

    public String describe() {
        return proposer.getName() + " gives " + give + " to " + partner.getName() + " for " + receive;
    }
}
