package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.RoadNetwork;
import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerKind;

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
        sb.append("Public victory points: ").append(state.getPublicVictoryPoints(p)).append('\n');
        sb.append("Resource cards in hand: ").append(p.getHandSize()).append(" (hidden)\n");
        sb.append("Development cards in hand: ").append(p.getDevelopmentCards().size()).append(" (hidden)\n");
        sb.append("Knights played: ").append(p.getKnightsPlayed()).append('\n');
        sb.append("Longest continuous road: ").append(RoadNetwork.longestRoad(state.getBoard(), p)).append('\n');
        for (BuildingType t : BuildingType.values()) {
            int n = state.getBoard().count(p, t);
            sb.append(t.getDisplayName()).append("s on the board: ").append(n)
                    .append(" (").append(t.getPieceLimit() - n).append(" left)\n");
        }
        sb.append("Harbors: ");
        java.util.Set<String> harbors = new java.util.TreeSet<>();
        state.getBoard().getBuildingsOf(p).forEach(b -> state.getBoard().getHarborsAt(b.getLocation())
                .forEach(h -> harbors.add(h.label())));
        sb.append(harbors.isEmpty() ? "none" : String.join(", ", harbors));
        for (Award a : Award.values()) {
            if (state.holdsAward(p, a)) {
                sb.append("\nHolds ").append(a.getDisplayName()).append(" (+").append(Award.POINTS).append(" VP)");
            }
        }
        dialogs.info(this, "Player details", sb.toString());
    }
}
