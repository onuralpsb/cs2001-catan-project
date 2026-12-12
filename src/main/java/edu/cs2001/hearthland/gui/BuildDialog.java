package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.logic.BuildPlan;
import edu.cs2001.hearthland.logic.BuildRequest;
import edu.cs2001.hearthland.logic.GameEngine;
import edu.cs2001.hearthland.logic.ResourceExchange;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.SettlementSite;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/**
 * Confirms a build: choose the site for a City/Metropolis, optionally use the road exchange,
 * and see immediately (via {@link GameEngine#previewBuild}) whether the build is legal.
 */
final class BuildDialog extends JDialog {

    private final GameEngine engine;
    private final BuildingCard card;
    final JComboBox<SettlementSite> siteBox = new JComboBox<>();
    final JCheckBox useExchange = new JCheckBox();
    final JComboBox<ResourceType> giveBox = new JComboBox<>(ResourceType.values());
    final JComboBox<ResourceType> receiveBox = new JComboBox<>(ResourceType.values());
    private final JLabel status = new JLabel(" ");
    final JButton buildButton = new JButton("Build");
    private BuildRequest result;

    BuildDialog(Frame owner, GameEngine engine, BuildingCard card) {
        super(owner, "Build " + card.getName(), true);
        this.engine = engine;
        this.card = card;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Player player = engine.getState().getActivePlayer();

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(3, 3, 3, 3);
        c.gridwidth = 2;
        form.add(new JLabel("<html><b>Cost:</b> " + card.getCost() + "</html>"), c);
        form.add(new JLabel("<html><b>Your hand:</b> " + player.getResources() + "</html>"), c);
        form.add(new JLabel("<html><b>Rule:</b> " + card.getBuildRule().describe() + "</html>"), c);

        if (card.getBuildRule().needsTargetSite()) {
            List<SettlementSite> sites = card.getBuildRule().eligibleSites(player.getTableau());
            for (SettlementSite s : sites) {
                siteBox.addItem(s);
            }
            siteBox.setRenderer(new DefaultListCellRenderer() {
                @Override
                public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                       boolean selected, boolean focus) {
                    String text = value instanceof SettlementSite s
                            ? s.getTop().getName() + " — site " + s.getId() : "(none available)";
                    return super.getListCellRendererComponent(list, text, index, selected, focus);
                }
            });
            c.gridwidth = 1;
            c.gridy = 3;
            form.add(new JLabel("Build on:"), c);
            c.gridx = 1;
            form.add(siteBox, c);
            c.gridx = 0;
        }

        int rate = engine.getExchangeRate(player);
        useExchange.setText("Use road exchange: pay one missing resource with " + rate
                + " identical cards (once per turn)");
        useExchange.setEnabled(rate > 0 && !engine.getState().isExchangeUsed());
        c.gridy = 4;
        c.gridwidth = 2;
        form.add(useExchange, c);
        JPanel exRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        exRow.add(new JLabel("Discard " + rate + " ×"));
        exRow.add(giveBox);
        exRow.add(new JLabel("to pay for 1 ×"));
        exRow.add(receiveBox);
        c.gridy = 5;
        form.add(exRow, c);
        preselectExchange(player);

        status.setFont(Palette.TITLE);
        c.gridy = 6;
        form.add(status, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        buttons.add(cancel);
        buttons.add(buildButton);
        cancel.addActionListener(e -> dispose());
        buildButton.addActionListener(e -> {
            result = currentRequest();
            dispose();
        });
        getRootPane().setDefaultButton(buildButton);

        siteBox.addActionListener(e -> updateStatus());
        useExchange.addActionListener(e -> updateStatus());
        giveBox.addActionListener(e -> updateStatus());
        receiveBox.addActionListener(e -> updateStatus());

        CardComponent preview = new CardComponent(card, x -> { }, x -> { });
        JPanel left = new JPanel(new FlowLayout());
        left.add(preview);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(left, BorderLayout.WEST);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        updateStatus();
        pack();
        setLocationRelativeTo(owner);
    }

    /** Suggests a sensible exchange: the missing type and the most plentiful other type. */
    private void preselectExchange(Player player) {
        var missing = player.getResources().missing(card.getCost());
        for (ResourceType t : ResourceType.values()) {
            if (missing.get(t) > 0) {
                receiveBox.setSelectedItem(t);
                break;
            }
        }
        ResourceType most = null;
        for (ResourceType t : ResourceType.values()) {
            if (t != receiveBox.getSelectedItem() && (most == null || player.count(t) > player.count(most))) {
                most = t;
            }
        }
        giveBox.setSelectedItem(most);
    }

    BuildRequest currentRequest() {
        SettlementSite site = (SettlementSite) siteBox.getSelectedItem();
        ResourceExchange ex = useExchange.isSelected()
                ? new ResourceExchange((ResourceType) giveBox.getSelectedItem(), (ResourceType) receiveBox.getSelectedItem())
                : null;
        return new BuildRequest(card.getId(), site == null ? null : site.getId(), ex);
    }

    void updateStatus() {
        giveBox.setEnabled(useExchange.isSelected());
        receiveBox.setEnabled(useExchange.isSelected());
        try {
            BuildPlan plan = engine.previewBuild(currentRequest());
            status.setForeground(new Color(0x1B7F3B));
            status.setText("<html>✔ You can build this. You will discard: " + plan.discarded() + "</html>");
            buildButton.setEnabled(true);
        } catch (GameRuleException e) {
            status.setForeground(new Color(0xB00020));
            status.setText("<html>✖ " + SwingUiDialogs.escape(e.getMessage()) + "</html>");
            buildButton.setEnabled(false);
        }
        pack();
    }

    String getStatusText() {
        return status.getText();
    }

    Optional<BuildRequest> showDialog() {
        setVisible(true);
        return Optional.ofNullable(result);
    }
}
