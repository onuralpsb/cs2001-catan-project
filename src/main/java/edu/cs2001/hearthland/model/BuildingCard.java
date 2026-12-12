package edu.cs2001.hearthland.model;

/**
 * Abstract base class for every card that can be built and placed in front of a player:
 * {@link Road}, {@link Settlement}, {@link City}, {@link Metropolis} and {@link Knight}.
 * <p>
 * Shared state: the building type (which fixes the cost) and whether the card is one of the
 * starting cards. Behaviour that differs per building is overridden by the subclasses and is
 * always called through a {@code BuildingCard} reference by the game engine (polymorphism):
 * victory points, production bonus, hand-limit bonus, build rule, placement and the
 * "when built" effect.
 */
public abstract class BuildingCard extends Card {

    private final BuildingType type;
    private final boolean startingCard;

    protected BuildingCard(String id, BuildingType type, boolean startingCard) {
        super(id);
        if (type == null) {
            throw new IllegalArgumentException("Building type is required");
        }
        this.type = type;
        this.startingCard = startingCard;
    }

    public final BuildingType getType() {
        return type;
    }

    /** Starting Settlement / starting Road cards are dealt during setup and are never bought. */
    public final boolean isStartingCard() {
        return startingCard;
    }

    /** Printed building cost. */
    public final ResourceBundle getCost() {
        return type.getCost();
    }

    @Override
    public final CardCategory getCategory() {
        return CardCategory.BUILDING;
    }

    @Override
    public String getName() {
        return type.getDisplayName();
    }

    /** Victory points while the card is visible (not covered by another card). */
    public int getVictoryPoints() {
        return 0;
    }

    /** Extra resource cards the owner draws in the production phase of their own turn. */
    public int getProductionBonus() {
        return 0;
    }

    /** How much this card raises the owner's Robber hand limit. */
    public int getHandLimitBonus() {
        return 0;
    }

    /** Placement prerequisite for this card. */
    public abstract BuildRule getBuildRule();

    /**
     * Places the card into the tableau.
     *
     * @param tableau the owner's tableau
     * @param siteId  site resolved by {@link BuildRule#resolveTarget}, or {@code null}
     */
    public abstract void placeInto(Tableau tableau, String siteId);

    /** Effect that happens immediately after the card is built (default: nothing). */
    public void onBuilt(GameContext context, Player owner) {
        // most buildings have no immediate effect
    }
}
