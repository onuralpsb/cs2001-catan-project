package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TurnPhase;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Right-hand panel: whose turn it is, the dice, what to do next, the action buttons and the
 * private hand of the player in front of the screen (hidden during a hot-seat handover).
 */
final class ControlPanel extends JPanel {

    final JLabel turnLabel = new JLabel(" ");
    final JLabel phaseLabel = new JLabel(" ");
    final DiceView dice = new DiceView();
    final JLabel hintLabel = new JLabel(" ");
    final JButton rollButton = new JButton("Roll dice");
    final JButton roadButton = new JButton("Build road");
    final JButton settlementButton = new JButton("Build settlement");
    final JButton cityButton = new JButton("Build city");
    final JButton buyCardButton = new JButton("Buy development card");
    final JButton playCardButton = new JButton("Play development card…");
    final JButton tradeButton = new JButton("Trade with a player…");
    final JButton bankButton = new JButton("Trade with the bank…");
    final JButton endTurnButton = new JButton("End turn");
    final JButton cancelButton = new JButton("Cancel placement");
    final JButton revealButton = new JButton("Show my hand");
    final JLabel handTitle = new JLabel("Your hand");
    private final Map<ResourceType, JLabel> resourceLabels = new EnumMap<>(ResourceType.class);
    final JLabel cardsLabel = new JLabel(" ");
    private final JPanel handPanel = new JPanel(new GridLayout(1, 5, 4, 0));

    ControlPanel(GameCommands commands) {
        super(new GridBagLayout());
        setBackground(Palette.PANEL);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setPreferredSize(new Dimension(300, 700));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 0, 2, 0);

        turnLabel.setFont(Palette.TITLE);
        phaseLabel.setFont(Palette.BODY);
        hintLabel.setFont(Palette.BODY);
        for (JLabel l : new JLabel[]{turnLabel, phaseLabel, hintLabel, handTitle, cardsLabel}) {
            l.setForeground(Palette.PANEL_TEXT);
        }
        hintLabel.setForeground(Palette.ACCENT);
        add(turnLabel, c);
        c.gridy++;
        add(phaseLabel, c);
        c.gridy++;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.WEST;
        add(dice, c);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy++;
        add(hintLabel, c);

        JButton[] buttons = {rollButton, roadButton, settlementButton, cityButton, buyCardButton, playCardButton,
                tradeButton, bankButton, endTurnButton, cancelButton};
        roadButton.setToolTipText("Costs " + BuildingType.ROAD.getCost());
        settlementButton.setToolTipText("Costs " + BuildingType.SETTLEMENT.getCost());
        cityButton.setToolTipText("Costs " + BuildingType.CITY.getCost() + "; replaces one of your settlements");
        buyCardButton.setToolTipText("Costs " + GameState.DEVELOPMENT_CARD_COST);
        rollButton.addActionListener(e -> commands.rollDice());
        roadButton.addActionListener(e -> commands.chooseBuild(BuildingType.ROAD));
        settlementButton.addActionListener(e -> commands.chooseBuild(BuildingType.SETTLEMENT));
        cityButton.addActionListener(e -> commands.chooseBuild(BuildingType.CITY));
        buyCardButton.addActionListener(e -> commands.buyDevelopmentCard());
        playCardButton.addActionListener(e -> commands.playDevelopmentCard());
        tradeButton.addActionListener(e -> commands.tradeWithPlayer());
        bankButton.addActionListener(e -> commands.tradeWithBank());
        endTurnButton.addActionListener(e -> commands.endTurn());
        cancelButton.addActionListener(e -> commands.cancelPlacement());
        revealButton.addActionListener(e -> commands.revealHand());
        c.insets = new Insets(8, 0, 2, 0);
        for (JButton b : buttons) {
            c.gridy++;
            add(b, c);
            c.insets = new Insets(2, 0, 2, 0);
        }

        c.gridy++;
        c.insets = new Insets(14, 0, 2, 0);
        handTitle.setFont(Palette.TITLE);
        add(handTitle, c);
        c.insets = new Insets(2, 0, 2, 0);
        handPanel.setOpaque(false);
        for (ResourceType t : ResourceType.values()) {
            JLabel l = new JLabel("0", SwingConstants.CENTER);
            l.setOpaque(true);
            l.setBackground(Palette.of(t));
            l.setForeground(Palette.textOn(Palette.of(t)));
            l.setFont(Palette.BODY.deriveFont(java.awt.Font.BOLD));
            l.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
            l.setToolTipText(t.getDisplayName());
            resourceLabels.put(t, l);
            handPanel.add(l);
        }
        c.gridy++;
        add(handPanel, c);
        c.gridy++;
        add(revealButton, c);
        c.gridy++;
        add(cardsLabel, c);
        c.gridy++;
        c.weighty = 1;
        add(new JLabel(" "), c);
    }

    /**
     * Updates labels and buttons.
     *
     * @param viewer      the player whose hand may be shown, or {@code null}
     * @param canAct      true if a human is active and may click now
     * @param handover    true while the screen waits for the next human
     * @param placing     the piece currently being placed, or {@code null}
     */
    void refresh(GameEngine engine, Player viewer, boolean canAct, boolean handover, BuildingType placing) {
        GameState s = engine.getState();
        Player active = s.getActivePlayer();
        TurnPhase phase = s.getPhase();
        turnLabel.setText(html((s.getTurnNumber() == 0 ? "Setup" : "Turn " + s.getTurnNumber()) + " · " + active.getName()
                + " (" + active.getKind() + ")"));
        turnLabel.setForeground(Palette.player(active.getSeat()).brighter());
        phaseLabel.setText(html(phase + (s.getFreeRoads() > 0 ? " · " + s.getFreeRoads() + " free road(s)" : "")));
        dice.setDice(s.getDie1(), s.getDie2());
        hintLabel.setText(html(hint(engine, canAct, handover, placing)));

        boolean action = canAct && phase == TurnPhase.ACTION;
        rollButton.setEnabled(canAct && phase == TurnPhase.ROLL);
        roadButton.setEnabled(action);
        settlementButton.setEnabled(action);
        cityButton.setEnabled(action);
        buyCardButton.setEnabled(action);
        playCardButton.setEnabled(canAct && (phase == TurnPhase.ROLL || phase == TurnPhase.ACTION) && !active.getDevelopmentCards().isEmpty());
        tradeButton.setEnabled(action);
        bankButton.setEnabled(action);
        endTurnButton.setEnabled(action);
        cancelButton.setEnabled(canAct && placing != null);
        cancelButton.setVisible(placing != null);

        revealButton.setVisible(handover);
        revealButton.setText(handover ? "I am " + active.getName() + " — show my hand" : "Show my hand");
        boolean showHand = viewer != null && !handover;
        handTitle.setText(showHand ? viewer.getName() + "'s hand" : "Hand hidden");
        for (ResourceType t : ResourceType.values()) {
            resourceLabels.get(t).setText(showHand ? t.getDisplayName().substring(0, 2) + " " + viewer.getCount(t) : "?");
        }
        handPanel.setVisible(showHand);
        cardsLabel.setText(showHand ? html(cardsText(s, viewer)) : html(handover
                ? "Pass the computer to " + active.getName() + ". The other players should look away."
                : "Only the human player's hand is shown."));
    }

    private static String hint(GameEngine engine, boolean canAct, boolean handover, BuildingType placing) {
        GameState s = engine.getState();
        if (s.isGameOver()) {
            return s.getWinner().map(Player::getName).orElse("?") + " has won. Use Game ▸ New game to play again.";
        }
        if (handover) {
            return "Waiting for " + s.getActivePlayer().getName() + ".";
        }
        if (!canAct) {
            return s.getActivePlayer().getName() + " is playing…";
        }
        if (placing != null) {
            return "Click a highlighted place on the board for your " + placing.getDisplayName().toLowerCase() + ".";
        }
        return switch (s.getPhase()) {
            case SETUP_SETTLEMENT -> "Click a highlighted intersection for your settlement.";
            case SETUP_ROAD -> "Click a highlighted path next to your new settlement for your road.";
            case ROLL -> "Roll the dice (you may play a development card first).";
            case MOVE_ROBBER -> "Click a highlighted tile to move the robber there.";
            case ACTION -> s.getFreeRoads() > 0 ? "Click a highlighted path for a free road."
                    : "Trade and build, then end your turn.";
            case GAME_OVER -> "The game is over.";
        };
    }

    private static String cardsText(GameState s, Player p) {
        StringBuilder sb = new StringBuilder();
        sb.append("<b>Development cards:</b> ");
        if (p.getDevelopmentCards().isEmpty()) {
            sb.append("none");
        }
        for (DevelopmentCard c : p.getDevelopmentCards()) {
            sb.append("<br>• ").append(SwingUiDialogs.escape(c.getName()));
            if (!c.isPlayable()) {
                sb.append(" (+1 VP)");
            } else if (p.getPurchaseTurn(c.getId()) == s.getTurnNumber()) {
                sb.append(" (new)");
            }
        }
        sb.append("<br><b>Knights played:</b> ").append(p.getKnightsPlayed());
        sb.append("<br><b>Victory points:</b> ").append(s.getTotalVictoryPoints(p));
        if (p.getHiddenVictoryPoints() > 0) {
            sb.append(" (").append(p.getHiddenVictoryPoints()).append(" hidden)");
        }
        for (Award a : Award.values()) {
            if (s.holdsAward(p, a)) {
                sb.append("<br>★ ").append(a.getDisplayName());
            }
        }
        sb.append("<br><br><span style='color:#BFCAD1'>Road: Brick + Wood<br>Settlement: Brick + Wood + Wool + Grain"
                + "<br>City: 2 Grain + 3 Ore<br>Development card: Wool + Grain + Ore</span>");
        return sb.toString();
    }

    private static String html(String text) {
        return "<html><div style='width:250px'>" + text + "</div></html>";
    }
}
