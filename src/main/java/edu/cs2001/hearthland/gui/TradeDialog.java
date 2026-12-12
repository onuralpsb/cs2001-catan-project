package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.logic.GameEngine;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.TradeOffer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/**
 * Lets the active player compose a trade with one other player: what they give and what they
 * want in return (any numbers). The partner is asked afterwards.
 */
final class TradeDialog extends JDialog {

    private final GameEngine engine;
    final JComboBox<Player> partnerBox = new JComboBox<>();
    final ResourcePicker givePicker;
    final ResourcePicker receivePicker;
    private final JLabel status = new JLabel(" ");
    final JButton offerButton = new JButton("Offer trade");
    private TradeOffer result;

    TradeDialog(Frame owner, GameEngine engine) {
        super(owner, "Trade (once per turn)", true);
        this.engine = engine;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Player me = engine.getState().getActivePlayer();
        for (Player p : engine.getState().getPlayers()) {
            if (p != me) {
                partnerBox.addItem(p);
            }
        }
        givePicker = new ResourcePicker(me.getResources(), 0);
        receivePicker = new ResourcePicker(null, 19);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 4);
        form.add(new JLabel("<html>Agree on the trade out loud, then enter it here. Ratios do not have to be 1:1."
                + "<br>The partner draws 1 resource card after a completed trade.</html>"), c);
        JPanel partnerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        partnerRow.add(new JLabel("Trade with:"));
        partnerRow.add(partnerBox);
        form.add(partnerRow, c);
        givePicker.setBorder(BorderFactory.createTitledBorder("You give (from your hand)"));
        form.add(givePicker, c);
        receivePicker.setBorder(BorderFactory.createTitledBorder("You receive"));
        form.add(receivePicker, c);
        status.setFont(Palette.TITLE);
        form.add(status, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        buttons.add(cancel);
        buttons.add(offerButton);
        cancel.addActionListener(e -> dispose());
        offerButton.addActionListener(e -> {
            result = currentOffer();
            dispose();
        });
        givePicker.addChangeListener(e -> updateStatus());
        receivePicker.addChangeListener(e -> updateStatus());
        partnerBox.addActionListener(e -> updateStatus());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        updateStatus();
        pack();
        setLocationRelativeTo(owner);
    }

    TradeOffer currentOffer() {
        Player partner = (Player) partnerBox.getSelectedItem();
        return new TradeOffer(partner == null ? "" : partner.getId(), givePicker.getBundle(), receivePicker.getBundle());
    }

    void updateStatus() {
        try {
            engine.validateTrade(currentOffer());
            status.setForeground(new Color(0x1B7F3B));
            status.setText("✔ Ready to offer.");
            offerButton.setEnabled(true);
        } catch (GameRuleException e) {
            status.setForeground(new Color(0xB00020));
            status.setText("<html>✖ " + SwingUiDialogs.escape(e.getMessage()) + "</html>");
            offerButton.setEnabled(false);
        }
    }

    String getStatusText() {
        return status.getText();
    }

    Optional<TradeOffer> showDialog() {
        setVisible(true);
        return Optional.ofNullable(result);
    }
}
