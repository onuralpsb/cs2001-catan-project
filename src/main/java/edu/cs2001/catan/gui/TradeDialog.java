package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.TradeOffer;

import java.awt.Component;
import java.awt.FlowLayout;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Composes a trade offer to another player; the engine's checks are shown live. */
final class TradeDialog extends FormDialog {

    final JComboBox<Player> partner = new JComboBox<>();
    final ResourcePicker give;
    final ResourcePicker receive;
    final JButton offerButton;
    private final GameEngine engine;
    private TradeOffer result;

    TradeDialog(Component parent, GameEngine engine) {
        super(parent, "Trade with a player");
        this.engine = engine;
        Player me = engine.getState().getActivePlayer();
        for (Player p : engine.getState().getPlayers()) {
            if (p != me) {
                partner.addItem(p);
            }
        }
        give = new ResourcePicker(me.getHand(), 0);
        receive = new ResourcePicker(null, 10);
        JPanel partnerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        partnerRow.add(new JLabel("Offer to: "));
        partnerRow.add(partner);
        addRow(partnerRow);
        addRow(new JLabel("<html>You <b>give</b> (your hand: " + me.getHand() + "):</html>"));
        addRow(give);
        addRow(new JLabel("<html>You <b>receive</b>:</html>"));
        addRow(receive);
        addRow(new JLabel("<html>Both sides need at least one card and the same resource cannot be on both sides."
                + "<br>The other player may accept or decline.</html>"));
        JButton cancel = addButton("Cancel");
        offerButton = addButton("Offer trade");
        cancel.addActionListener(e -> dispose());
        offerButton.addActionListener(e -> {
            result = currentOffer();
            dispose();
        });
        give.addChangeListener(e -> validateOffer());
        receive.addChangeListener(e -> validateOffer());
        partner.addActionListener(e -> validateOffer());
        validateOffer();
    }

    TradeOffer currentOffer() {
        return new TradeOffer(engine.getState().getActivePlayer(), (Player) partner.getSelectedItem(),
                give.getBundle(), receive.getBundle());
    }

    /** Enables "Offer trade" only for an offer the engine accepts; otherwise shows why not. */
    void validateOffer() {
        try {
            engine.checkTrade(currentOffer());
            setStatus("Ready to offer.", true);
            offerButton.setEnabled(true);
        } catch (GameRuleException e) {
            setStatus(e.getMessage(), false);
            offerButton.setEnabled(false);
        }
    }

    Optional<TradeOffer> showDialog() {
        showUntilClosed();
        return Optional.ofNullable(result);
    }
}
