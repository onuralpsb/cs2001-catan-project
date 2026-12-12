package edu.cs2001.catan.model;

/** Worth 1 hidden victory point; never played. */
public final class VictoryPointCard extends DevelopmentCard {

    private final String buildingName;

    public VictoryPointCard(String id, String buildingName) {
        super(id);
        this.buildingName = buildingName;
    }

    @Override
    public DevelopmentCardKind getKind() {
        return DevelopmentCardKind.VICTORY_POINT;
    }

    @Override
    public String getName() {
        return buildingName;
    }

    @Override
    public String getRulesText() {
        return "1 victory point. Keep it hidden; it counts as soon as you reach 10 points on your turn.";
    }

    @Override
    public boolean isPlayable() {
        return false;
    }

    @Override
    public int getVictoryPoints() {
        return 1;
    }

    @Override
    public void play(GameContext context, DevCardChoice choice) {
        throw new IllegalStateException("Victory point cards are never played");
    }
}
