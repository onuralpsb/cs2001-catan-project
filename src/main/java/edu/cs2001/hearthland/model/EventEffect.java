package edu.cs2001.hearthland.model;

/**
 * Effect of an event card. Each event card is composed with one effect implementation
 * (Robber, Charity, Abundance, Harvest Festival, New Year) and the engine resolves it through
 * this interface without knowing the concrete class.
 */
public interface EventEffect {

    /** Title printed on the card. */
    String getTitle();

    /** Rules text printed on the card. */
    String getRulesText();

    /** Resolves the effect. Called after the card has been moved to the event discard pile. */
    void resolve(GameContext context);
}
