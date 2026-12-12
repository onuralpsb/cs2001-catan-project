package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.SettlementSite;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;

/** Public view of one player's built cards. */
final class TableauPanel extends JPanel {

    TableauPanel(GameState state, Player player) {
        super(new BorderLayout(4, 4));
        boolean active = state.getActivePlayer() == player;
        setBackground(active ? Palette.TABLE_LIGHT : Palette.TABLE);
        StringBuilder title = new StringBuilder();
        title.append(player.getName()).append(" (").append(player.getKind()).append(")  —  ")
                .append(state.getVictoryPoints(player)).append(" VP  —  ")
                .append(player.getHandSize()).append(" card(s) in hand");
        for (Award a : Award.values()) {
            if (state.holdsAward(player, a)) {
                title.append("  —  ★ ").append(a.getDisplayName());
            }
        }
        if (active) {
            title.append("  —  ACTIVE");
        }
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(active ? Palette.ACTIVE_PLAYER : new Color(0x6B8A74), active ? 3 : 1),
                title.toString());
        border.setTitleColor(active ? Palette.ACTIVE_PLAYER : Color.WHITE);
        border.setTitleFont(Palette.TITLE);
        setBorder(border);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        row.setOpaque(false);
        row.add(group("Roads (" + player.getTableau().getRoadCount() + ")",
                new StackComponent(new ArrayList<BuildingCard>(player.getTableau().getRoads()), true)));
        for (SettlementSite site : player.getTableau().getSites()) {
            row.add(group(site.getTop().getName().replace("Metropolis: ", ""),
                    new StackComponent(site.getStack(), false)));
        }
        List<BuildingCard> knights = new ArrayList<>(player.getTableau().getKnights());
        if (!knights.isEmpty()) {
            row.add(group("Knights (" + knights.size() + ")", new StackComponent(knights, true)));
        }
        add(row, BorderLayout.CENTER);
    }

    private static JPanel group(String caption, StackComponent stack) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        JLabel label = new JLabel(caption);
        label.setForeground(Color.WHITE);
        label.setFont(Palette.SMALL);
        p.add(label, BorderLayout.NORTH);
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        holder.setOpaque(false);
        holder.add(stack);
        p.add(holder, BorderLayout.CENTER);
        return p;
    }
}
