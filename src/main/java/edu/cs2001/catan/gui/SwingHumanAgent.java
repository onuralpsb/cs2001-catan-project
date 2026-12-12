package edu.cs2001.catan.gui;

import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerAgent;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.TradeOffer;

import java.awt.Component;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JLabel;

/**
 * Asks a human player for decisions with modal Swing dialogs. In games with several humans it
 * first asks the others to hand over the computer so that private hands stay private.
 */
final class SwingHumanAgent implements PlayerAgent {

    private final Component parent;
    private final UiDialogs dialogs;
    private final Supplier<Player> viewer;
    private final Consumer<Player> viewerChanged;

    /**
     * @param viewer        who is currently in front of the screen ({@code null} = nobody)
     * @param viewerChanged called after a handover
     */
    SwingHumanAgent(Component parent, UiDialogs dialogs, Supplier<Player> viewer, Consumer<Player> viewerChanged) {
        this.parent = parent;
        this.dialogs = dialogs;
        this.viewer = viewer;
        this.viewerChanged = viewerChanged;
    }

    private void ensureViewer(Player p, GameState state, String reason) {
        if (state.getHumanCount() > 1 && viewer.get() != p) {
            viewerChanged.accept(null);
            dialogs.handover(parent, p.getName(), reason);
        }
        viewerChanged.accept(p);
    }

    @Override
    public ResourceBundle chooseDiscard(GameState state, Player player, int count) {
        ensureViewer(player, state, "A 7 was rolled: " + player.getName() + " must return " + count + " cards to the bank.");
        FormDialog d = new FormDialog(parent, "Seven rolled — " + player.getName() + " returns " + count + " card(s)");
        ResourcePicker picker = new ResourcePicker(player.getHand(), 0);
        d.addRow(new JLabel("<html>You hold " + player.getHandSize() + " cards, more than " + GameState.DISCARD_LIMIT
                + ".<br>Choose exactly <b>" + count + "</b> cards to return to the bank.</html>"));
        d.addRow(picker);
        JButton ok = d.addButton("Return cards");
        Runnable validate = () -> {
            int chosen = picker.getBundle().total();
            ok.setEnabled(chosen == count);
            d.setStatus(chosen == count ? "Ready." : "Selected " + chosen + " of " + count + ".", chosen == count);
        };
        picker.addChangeListener(e -> validate.run());
        validate.run();
        final ResourceBundle[] answer = new ResourceBundle[1];
        ok.addActionListener(e -> {
            answer[0] = picker.getBundle();
            d.dispose();
        });
        d.showUntilClosed();
        return answer[0]; // null (window closed): the engine chooses automatically
    }

    @Override
    public boolean acceptTrade(GameState state, TradeOffer offer) {
        Player self = offer.partner();
        ensureViewer(self, state, offer.proposer().getName() + " offers " + self.getName() + " a trade.");
        FormDialog d = new FormDialog(parent, "Trade offer for " + self.getName());
        boolean canPay = self.canAfford(offer.receive());
        d.addRow(new JLabel("<html><b>" + SwingUiDialogs.escape(offer.proposer().getName()) + "</b> gives you: <b>" + offer.give()
                + "</b><br>and wants from you: <b>" + offer.receive() + "</b><br><br>Your hand: " + self.getHand() + "</html>"));
        if (!canPay) {
            d.setStatus("You do not have the requested cards, so you can only decline.", false);
        }
        JButton decline = d.addButton("Decline");
        JButton accept = d.addButton("Accept");
        accept.setEnabled(canPay);
        final boolean[] answer = {false};
        accept.addActionListener(e -> {
            answer[0] = true;
            d.dispose();
        });
        decline.addActionListener(e -> d.dispose());
        d.showUntilClosed();
        return answer[0];
    }
}
