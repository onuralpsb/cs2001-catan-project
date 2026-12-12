package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** Scoreboard rows: one public summary per player. */
final class PlayersTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Seat", "Name", "Type", "VP", "Hand", "Roads", "Settlements",
            "Cities", "Metropolises", "Knights", "Special cards"};

    private GameState state;
    private final List<Player> rows = new ArrayList<>();

    void setState(GameState state) {
        this.state = state;
        rows.clear();
        if (state != null) {
            rows.addAll(state.getPlayers());
        }
        fireTableDataChanged();
    }

    /** Player shown in a model row (use convertRowIndexToModel first when the view is sorted). */
    Player getPlayerAt(int modelRow) {
        return rows.get(modelRow);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case 0, 3, 4, 5, 6, 7, 8, 9 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int row, int column) {
        Player p = rows.get(row);
        return switch (column) {
            case 0 -> state.getPlayers().indexOf(p) + 1;
            case 1 -> p.getName() + (state.getActivePlayer() == p ? "  ◀ active" : "");
            case 2 -> p.getKind().toString();
            case 3 -> state.getVictoryPoints(p);
            case 4 -> p.getHandSize();
            case 5 -> p.getTableau().getRoadCount();
            case 6 -> p.getTableau().countVisible(BuildingType.SETTLEMENT);
            case 7 -> p.getTableau().countVisible(BuildingType.CITY);
            case 8 -> p.getTableau().countVisible(BuildingType.METROPOLIS);
            case 9 -> p.getTableau().getKnightCount();
            case 10 -> {
                List<String> held = new ArrayList<>();
                for (Award a : Award.values()) {
                    if (state.holdsAward(p, a)) {
                        held.add(a.getDisplayName());
                    }
                }
                yield String.join(", ", held);
            }
            default -> throw new IndexOutOfBoundsException(column);
        };
    }
}
