package edu.cs2001.catan.model;

/** Move the robber and steal one card; counts towards Largest Army. */
public final class KnightCard extends DevelopmentCard {

    public KnightCard(String id) {
        super(id);
    }

    @Override
    public DevelopmentCardKind getKind() {
        return DevelopmentCardKind.KNIGHT;
    }

    @Override
    public String getRulesText() {
        return "Move the robber to another tile and steal 1 random resource card from a player with a building there. Counts towards Largest Army.";
    }

    @Override
    public boolean countsForArmy() {
        return true;
    }

    @Override
    public void play(GameContext context, DevCardChoice choice) {
        context.log(context.getActivePlayer().getName() + " plays a Knight.");
        context.startRobberMove();
    }
}
