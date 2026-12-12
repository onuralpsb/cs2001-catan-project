package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.RoadNetwork;
import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** Scoreboard rows: one public summary per player (hidden cards are only counted). */
final class PlayersTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Seat", "Name", "Type", "Public VP", "Resource cards", "Development cards",
            "Knights played", "Longest road", "Roads", "Settlements", "Cities", "Awards"};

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
        return column == 1 || column == 2 || column == 11 ? String.class : Integer.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        Player p = rows.get(row);
        return switch (column) {
            case 0 -> p.getSeat() + 1;
            case 1 -> p.getName() + (state.getActivePlayer() == p ? "  ◀ active" : "");
            case 2 -> p.getKind().toString();
            case 3 -> state.getPublicVictoryPoints(p);
            case 4 -> p.getHandSize();
            case 5 -> p.getDevelopmentCards().size();
            case 6 -> p.getKnightsPlayed();
            case 7 -> RoadNetwork.longestRoad(state.getBoard(), p);
            case 8 -> state.getBoard().count(p, BuildingType.ROAD);
            case 9 -> state.getBoard().count(p, BuildingType.SETTLEMENT);
            case 10 -> state.getBoard().count(p, BuildingType.CITY);
            case 11 -> {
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
