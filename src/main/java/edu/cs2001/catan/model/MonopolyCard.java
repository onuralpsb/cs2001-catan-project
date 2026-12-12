package edu.cs2001.catan.model;

/** Name a resource: every other player gives you all their cards of that type. */
public final class MonopolyCard extends DevelopmentCard {

    public MonopolyCard(String id) {
        super(id);
    }

    @Override
    public DevelopmentCardKind getKind() {
        return DevelopmentCardKind.MONOPOLY;
    }

    @Override
    public String getRulesText() {
        return "Name a resource. Every other player must give you all their cards of that type.";
    }

    @Override
    public void validate(GameContext context, DevCardChoice choice) throws GameRuleException {
        super.validate(context, choice);
        if (choice == null || choice.first() == null) {
            throw new GameRuleException("Choose the resource for Monopoly.");
        }
    }

    @Override
    public void play(GameContext context, DevCardChoice choice) {
        Player p = context.getActivePlayer();
        int n = context.collectFromOthers(p, choice.first());
        context.log(p.getName() + " plays Monopoly on " + choice.first() + " and collects " + n + " card(s).");
    }
}
