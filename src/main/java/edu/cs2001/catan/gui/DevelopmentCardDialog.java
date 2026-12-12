package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.model.DevCardChoice;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceType;

import java.awt.Component;
import java.awt.FlowLayout;
import java.util.Optional;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/** Chooses one of the active player's development cards and, for Windfall and Monopoly, the resources. */
final class DevelopmentCardDialog extends FormDialog {

    /** The card to play and the player's choices. */
    record Play(String cardId, DevCardChoice choice) {
    }

    final DefaultListModel<DevelopmentCard> cards = new DefaultListModel<>();
    final JList<DevelopmentCard> list = new JList<>(cards);
    final JLabel description = new JLabel(" ");
    final JComboBox<ResourceType> first = new JComboBox<>(ResourceType.values());
    final JComboBox<ResourceType> second = new JComboBox<>(ResourceType.values());
    private final JPanel choiceRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    final JButton playButton;
    private final GameEngine engine;
    private Play result;

    DevelopmentCardDialog(Component parent, GameEngine engine) {
        super(parent, "Play a development card");
        this.engine = engine;
        Player me = engine.getState().getActivePlayer();
        me.getDevelopmentCards().forEach(cards::addElement);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(6);
        addRow(new JLabel("<html>One development card per turn, never in the turn you bought it.<br>"
                + "Victory point cards are never played; they count automatically.</html>"));
        addRow(new JScrollPane(list));
        addRow(description);
        choiceRow.add(new JLabel("Resource(s):"));
        choiceRow.add(first);
        choiceRow.add(second);
        addRow(choiceRow);
        JButton cancel = addButton("Cancel");
        playButton = addButton("Play card");
        cancel.addActionListener(e -> dispose());
        playButton.addActionListener(e -> {
            result = new Play(list.getSelectedValue().getId(), currentChoice());
            dispose();
        });
        list.addListSelectionListener(e -> update());
        first.addActionListener(e -> update());
        second.addActionListener(e -> update());
        for (int i = 0; i < cards.size(); i++) {
            if (engine.canPlayNow(cards.get(i))) {
                list.setSelectedIndex(i);
                break;
            }
        }
        update();
    }

    DevCardChoice currentChoice() {
        DevelopmentCard c = list.getSelectedValue();
        if (c == null) {
            return DevCardChoice.NONE;
        }
        return switch (c.getKind()) {
            case WINDFALL -> DevCardChoice.of((ResourceType) first.getSelectedItem(), (ResourceType) second.getSelectedItem());
            case MONOPOLY -> DevCardChoice.of((ResourceType) first.getSelectedItem());
            default -> DevCardChoice.NONE;
        };
    }

    void update() {
        DevelopmentCard c = list.getSelectedValue();
        boolean needsFirst = c != null && (c.getKind() == DevelopmentCardKind.WINDFALL || c.getKind() == DevelopmentCardKind.MONOPOLY);
        choiceRow.setVisible(needsFirst);
        second.setVisible(c != null && c.getKind() == DevelopmentCardKind.WINDFALL);
        if (c == null) {
            description.setText(" ");
            setStatus("Select a card.", false);
            playButton.setEnabled(false);
            return;
        }
        description.setText("<html><b>" + SwingUiDialogs.escape(c.getName()) + ":</b> " + SwingUiDialogs.escape(c.getRulesText()) + "</html>");
        Player me = engine.getState().getActivePlayer();
        String problem = null;
        if (!c.isPlayable()) {
            problem = "Victory point cards are never played.";
        } else if (engine.getState().isDevelopmentCardPlayed()) {
            problem = "You have already played a development card this turn.";
        } else if (me.getPurchaseTurn(c.getId()) == engine.getState().getTurnNumber()) {
            problem = "You bought this card this turn; play it in a later turn.";
        } else {
            try {
                c.validate(engine, currentChoice());
            } catch (GameRuleException e) {
                problem = e.getMessage();
            }
        }
        setStatus(problem == null ? "Ready to play." : problem, problem == null);
        playButton.setEnabled(problem == null);
        pack();
    }

    Optional<Play> showDialog() {
        showUntilClosed();
        return Optional.ofNullable(result);
    }
}
