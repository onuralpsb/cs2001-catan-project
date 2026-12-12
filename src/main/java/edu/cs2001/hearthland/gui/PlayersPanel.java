package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerKind;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.table.TableRowSorter;

/** Sortable and filterable scoreboard (JTable) with a details action. */
final class PlayersPanel extends JPanel {

    final PlayersTableModel model = new PlayersTableModel();
    final JTable table = new JTable(model);
    final TableRowSorter<PlayersTableModel> sorter = new TableRowSorter<>(model);
    final JComboBox<String> filter = new JComboBox<>(new String[]{"All players", "Humans only", "Computers only"});
    final JButton detailsButton = new JButton("Show details of selected player");
    private final UiDialogs dialogs;
    private GameState state;

    PlayersPanel(UiDialogs dialogs) {
        super(new BorderLayout(4, 4));
        this.dialogs = dialogs;
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(false);
        sorter.setSortKeys(List.of(new RowSorter.SortKey(3, SortOrder.DESCENDING)));
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Show:"));
        top.add(filter);
        top.add(new JLabel("   Click a column header to sort."));
        add(top, BorderLayout.NORTH);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(detailsButton);
        add(bottom, BorderLayout.SOUTH);

        filter.addActionListener(e -> applyFilter());
        detailsButton.addActionListener(e -> showDetails());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetails();
                }
            }
        });
    }

    void setState(GameState state) {
        this.state = state;
        model.setState(state);
    }

    private void applyFilter() {
        int i = filter.getSelectedIndex();
        if (i == 0) {
            sorter.setRowFilter(null);
        } else {
            String wanted = (i == 1 ? PlayerKind.HUMAN : PlayerKind.COMPUTER).toString();
            sorter.setRowFilter(RowFilter.regexFilter("^" + wanted + "$", 2));
        }
    }

    /** Player of the selected view row, mapped to the model (works when sorted/filtered). */
    Player getSelectedPlayer() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.getPlayerAt(table.convertRowIndexToModel(viewRow));
    }

    void showDetails() {
        Player p = getSelectedPlayer();
        if (p == null) {
            dialogs.error(this, "No player selected", "Select a player in the table first.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(p.getName()).append(" (").append(p.getKind()).append(")\n\n");
        sb.append("Victory points: ").append(state.getVictoryPoints(p)).append('\n');
        sb.append("Resource cards in hand: ").append(p.getHandSize()).append(" (hidden)\n");
        sb.append("Robber hand limit: ").append(p.getHandLimit()).append('\n');
        sb.append("Production bonus on own turn: +").append(p.getTableau().getProductionBonus()).append('\n');
        sb.append("Roads: ").append(p.getTableau().getRoadCount()).append(", Knights: ")
                .append(p.getTableau().getKnightCount()).append('\n');
        sb.append("Sites: ");
        p.getTableau().getSites().forEach(s -> sb.append("\n  • ").append(s.getTop().getName())
                .append(s.getStack().size() > 1 ? " (covers " + (s.getStack().size() - 1) + " card(s))" : ""));
        for (Award a : Award.values()) {
            if (state.holdsAward(p, a)) {
                sb.append("\nHolds ").append(a.getDisplayName()).append(" (+2 VP)");
            }
        }
        dialogs.info(this, "Player details", sb.toString());
    }
}
