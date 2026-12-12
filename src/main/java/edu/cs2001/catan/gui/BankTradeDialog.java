package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.ResourceType;

import java.awt.Component;
import java.awt.FlowLayout;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Trades with the bank at 4:1, or 3:1 / 2:1 with a harbor. */
final class BankTradeDialog extends FormDialog {

    /** What to give and what to receive. */
    record BankTrade(ResourceType give, ResourceType receive) {
    }

    final JComboBox<ResourceType> give = new JComboBox<>(ResourceType.values());
    final JComboBox<ResourceType> receive = new JComboBox<>(ResourceType.values());
    final JLabel rateLabel = new JLabel(" ");
    final JButton tradeButton;
    private final GameEngine engine;
    private BankTrade result;

    BankTradeDialog(Component parent, GameEngine engine) {
        super(parent, "Trade with the bank");
        this.engine = engine;
        StringBuilder rates = new StringBuilder("<html>Your rates: ");
        for (ResourceType t : ResourceType.values()) {
            rates.append(t).append(' ').append(engine.bankRate(t)).append(":1 &nbsp; ");
        }
        addRow(new JLabel(rates + "<br>Your hand: " + engine.getState().getActivePlayer().getHand() + "</html>"));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.add(new JLabel("Give"));
        row.add(rateLabel);
        row.add(give);
        row.add(new JLabel("and receive 1"));
        row.add(receive);
        receive.setSelectedIndex(1);
        addRow(row);
        JButton cancel = addButton("Cancel");
        tradeButton = addButton("Trade");
        cancel.addActionListener(e -> dispose());
        tradeButton.addActionListener(e -> {
            result = new BankTrade((ResourceType) give.getSelectedItem(), (ResourceType) receive.getSelectedItem());
            dispose();
        });
        give.addActionListener(e -> validateTrade());
        receive.addActionListener(e -> validateTrade());
        validateTrade();
    }

    void validateTrade() {
        ResourceType g = (ResourceType) give.getSelectedItem();
        rateLabel.setText(Integer.toString(engine.bankRate(g)));
        try {
            engine.checkBankTrade(g, (ResourceType) receive.getSelectedItem());
            setStatus("Ready to trade.", true);
            tradeButton.setEnabled(true);
        } catch (GameRuleException e) {
            setStatus(e.getMessage(), false);
            tradeButton.setEnabled(false);
        }
    }

    Optional<BankTrade> showDialog() {
        showUntilClosed();
        return Optional.ofNullable(result);
    }
}
