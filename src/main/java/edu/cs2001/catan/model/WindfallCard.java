package edu.cs2001.catan.model;

/** Take any two resource cards from the bank. */
public final class WindfallCard extends DevelopmentCard {

    public WindfallCard(String id) {
        super(id);
    }

    @Override
    public DevelopmentCardKind getKind() {
        return DevelopmentCardKind.WINDFALL;
    }

    @Override
    public String getRulesText() {
        return "Take any 2 resource cards from the bank (they may be of the same type).";
    }

    @Override
    public void validate(GameContext context, DevCardChoice choice) throws GameRuleException {
        super.validate(context, choice);
        if (choice == null || choice.first() == null || choice.second() == null) {
            throw new GameRuleException("Choose the two resources you want from the bank.");
        }
        ResourceBundle wanted = ResourceBundle.of(choice.first(), 1).plus(ResourceBundle.of(choice.second(), 1));
        for (ResourceType t : ResourceType.values()) {
            if (wanted.get(t) > context.bankCount(t)) {
                throw new GameRuleException("The bank does not have " + wanted.get(t) + " " + t + " left.");
            }
        }
    }

    @Override
    public void play(GameContext context, DevCardChoice choice) {
        Player p = context.getActivePlayer();
        context.giveFromBank(p, choice.first(), 1);
        context.giveFromBank(p, choice.second(), 1);
        context.log(p.getName() + " plays Windfall and takes " + choice.first() + " and " + choice.second() + " from the bank.");
    }
}
