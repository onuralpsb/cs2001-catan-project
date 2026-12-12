package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.CharityGift;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerAgent;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.TradeOffer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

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
            dialogs.handover(parent, p.getName(), reason);
        }
        viewerChanged.accept(p);
    }

    @Override
    public ResourceBundle chooseDiscards(Player self, int count, GameState state) {
        ensureViewer(self, state, "The Robber: " + self.getName() + " must discard " + count + " cards.");
        DecisionDialog d = new DecisionDialog("Robber — " + self.getName() + " discards " + count + " card(s)");
        ResourcePicker picker = new ResourcePicker(self.getResources(), 0);
        d.body.add(new JLabel("<html>You hold " + self.getHandSize() + " cards; your limit is " + self.getHandLimit()
                + ".<br>Choose exactly <b>" + count + "</b> cards to discard.</html>"), d.row());
        d.body.add(picker, d.row());
        JButton ok = d.addButton("Discard");
        Runnable validate = () -> {
            int chosen = picker.getBundle().total();
            ok.setEnabled(chosen == count);
            d.status.setText(chosen == count ? "✔ Ready." : "Selected " + chosen + " of " + count + ".");
        };
        picker.addChangeListener(e -> validate.run());
        validate.run();
        final ResourceBundle[] answer = new ResourceBundle[1];
        ok.addActionListener(e -> {
            answer[0] = picker.getBundle();
            d.dispose();
        });
        d.showUntilClosed();
        return answer[0]; // null (window closed) -> engine falls back to an automatic choice
    }

    @Override
    public CharityGift chooseCharityGift(Player self, List<Player> recipients, GameState state) {
        ensureViewer(self, state, "Charity: " + self.getName() + " must give away 1 resource card.");
        DecisionDialog d = new DecisionDialog("Charity — " + self.getName() + " gives 1 card");
        JComboBox<ResourceType> resource = new JComboBox<>();
        for (ResourceType t : ResourceType.values()) {
            if (self.count(t) > 0) {
                resource.addItem(t);
            }
        }
        JComboBox<Player> recipient = new JComboBox<>(recipients.toArray(new Player[0]));
        d.body.add(new JLabel("<html>You have the most victory points. Give 1 resource card to a player with fewer"
                + " points.<br>Your hand: " + self.getResources() + "</html>"), d.row());
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.add(new JLabel("Give 1 ×"));
        row.add(resource);
        row.add(new JLabel("to"));
        row.add(recipient);
        d.body.add(row, d.row());
        JButton ok = d.addButton("Give");
        final CharityGift[] answer = new CharityGift[1];
        ok.addActionListener(e -> {
            answer[0] = new CharityGift((ResourceType) resource.getSelectedItem(),
                    ((Player) recipient.getSelectedItem()).getId());
            d.dispose();
        });
        d.showUntilClosed();
        return answer[0];
    }

    @Override
    public boolean respondToTrade(Player self, Player proposer, TradeOffer offer, GameState state) {
        ensureViewer(self, state, proposer.getName() + " offers " + self.getName() + " a trade.");
        DecisionDialog d = new DecisionDialog("Trade offer for " + self.getName());
        boolean canPay = self.getResources().containsAll(offer.receive());
        d.body.add(new JLabel("<html><b>" + SwingUiDialogs.escape(proposer.getName()) + "</b> gives you: <b>" + offer.give()
                + "</b><br>and wants from you: <b>" + offer.receive() + "</b><br><br>Your hand: " + self.getResources()
                + "<br>If you accept, you also draw 1 resource card from the deck.</html>"), d.row());
        if (!canPay) {
            d.status.setText("You do not have the requested cards, so you can only decline.");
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

    /** Small modal dialog skeleton shared by the three decisions. */
    private final class DecisionDialog extends JDialog {
        final JPanel body = new JPanel(new GridBagLayout());
        final JLabel status = new JLabel(" ");
        private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        private int rows;

        DecisionDialog(String title) {
            super(parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent), title,
                    ModalityType.APPLICATION_MODAL);
            setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            body.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            status.setForeground(new Color(0x8A5A00));
            getContentPane().setLayout(new BorderLayout());
            getContentPane().add(body, BorderLayout.CENTER);
            JPanel south = new JPanel(new BorderLayout());
            south.add(status, BorderLayout.WEST);
            south.add(buttons, BorderLayout.EAST);
            south.setBorder(BorderFactory.createEmptyBorder(0, 10, 6, 6));
            getContentPane().add(south, BorderLayout.SOUTH);
        }

        GridBagConstraints row() {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = rows++;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(4, 4, 4, 4);
            return c;
        }

        JButton addButton(String text) {
            JButton b = new JButton(text);
            buttons.add(b);
            return b;
        }

        void showUntilClosed() {
            pack();
            setLocationRelativeTo(parent);
            setVisible(true);
        }
    }
}
