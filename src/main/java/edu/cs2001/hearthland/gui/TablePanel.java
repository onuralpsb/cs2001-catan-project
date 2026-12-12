package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.logic.GameEngine;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.Card;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.TurnPhase;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.TitledBorder;

/**
 * The main game screen: status header, card market, every player's tableau, the private hand
 * of the player in front of the screen and the action buttons. It only displays state and
 * forwards button clicks to {@link GameCommands}; all rules are in the engine.
 */
final class TablePanel extends JPanel {

    static final String CMD_PRODUCE = "produce";
    static final String CMD_BUILD = "build";
    static final String CMD_TRADE = "trade";
    static final String CMD_END = "end";
    static final String CMD_REVEAL = "reveal";

    private final GameCommands commands;

    private final JLabel turnLabel = new JLabel();
    private final JLabel decksLabel = new JLabel();
    private final JLabel hintLabel = new JLabel();

    private final JPanel marketRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
    private final JPanel metropolisRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
    private final JPanel playersBox = new JPanel();
    private final HandView handView = new HandView();

    final JButton produceButton = new JButton("1. Produce resources");
    final JButton buildButton = new JButton("Build selected card…");
    final JButton tradeButton = new JButton("Trade…");
    final JButton endTurnButton = new JButton("End turn");
    final JButton revealButton = new JButton();
    private final JLabel handoverLabel = new JLabel("", SwingConstants.CENTER);
    private final JTextArea infoArea = new JTextArea(10, 22);

    private final CardLayout centerCards = new CardLayout();
    private final JPanel center = new JPanel(centerCards);

    private final List<CardComponent> cardViews = new ArrayList<>();
    private String selectedCardId;

    TablePanel(GameCommands commands) {
        super(new BorderLayout());
        this.commands = commands;
        setBackground(Palette.TABLE);

        add(createHeader(), BorderLayout.NORTH);

        JPanel board = new JPanel();
        board.setLayout(new BoxLayout(board, BoxLayout.Y_AXIS));
        board.setBackground(Palette.TABLE);
        board.add(createMarketArea());
        playersBox.setLayout(new BoxLayout(playersBox, BoxLayout.Y_AXIS));
        playersBox.setOpaque(false);
        board.add(playersBox);
        JScrollPane scroll = new JScrollPane(board);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        center.add(scroll, "board");
        center.add(createHandoverPanel(), "handover");
        add(center, BorderLayout.CENTER);

        add(createActionPanel(), BorderLayout.EAST);
        add(handView, BorderLayout.SOUTH);

        ActionButtonHandler handler = new ActionButtonHandler();
        for (JButton b : List.of(produceButton, buildButton, tradeButton, endTurnButton, revealButton)) {
            b.addActionListener(handler);
        }
        produceButton.setActionCommand(CMD_PRODUCE);
        buildButton.setActionCommand(CMD_BUILD);
        tradeButton.setActionCommand(CMD_TRADE);
        endTurnButton.setActionCommand(CMD_END);
        revealButton.setActionCommand(CMD_REVEAL);
    }

    /** Private inner event handler for the action buttons (required ActionListener class). */
    private final class ActionButtonHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (e.getActionCommand()) {
                case CMD_PRODUCE -> commands.produceResources();
                case CMD_BUILD -> commands.build(selectedCardId);
                case CMD_TRADE -> commands.trade();
                case CMD_END -> commands.endTurn();
                case CMD_REVEAL -> commands.revealHand();
                default -> throw new IllegalStateException("Unknown command " + e.getActionCommand());
            }
        }
    }

    private JComponent createHeader() {
        JPanel header = new JPanel(new GridBagLayout());
        header.setBackground(new Color(0x23382B));
        header.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        turnLabel.setFont(Palette.BIG);
        turnLabel.setForeground(Color.WHITE);
        decksLabel.setForeground(new Color(0xD8E3DA));
        hintLabel.setForeground(Palette.ACTIVE_PLAYER);
        hintLabel.setFont(Palette.TITLE);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0;
        header.add(turnLabel, c);
        c.gridy = 1;
        header.add(decksLabel, c);
        c.gridy = 2;
        header.add(hintLabel, c);
        return header;
    }

    private JComponent createMarketArea() {
        JPanel area = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        area.setOpaque(false);
        marketRow.setOpaque(false);
        metropolisRow.setOpaque(false);
        area.add(titled(marketRow, "Card market (click to select, double-click to build)"));
        area.add(titled(metropolisRow, "Metropolis supply"));
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }

    private static JComponent titled(JComponent c, String title) {
        TitledBorder b = BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(0x6B8A74)), title);
        b.setTitleColor(Color.WHITE);
        b.setTitleFont(Palette.TITLE);
        c.setBorder(b);
        return c;
    }

    private JComponent createHandoverPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Palette.TABLE);
        handoverLabel.setFont(Palette.BIG.deriveFont(24f));
        handoverLabel.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Hands are private. Other players, please look away.", SwingConstants.CENTER);
        sub.setForeground(new Color(0xD8E3DA));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(8, 8, 8, 8);
        p.add(handoverLabel, c);
        c.gridy = 1;
        p.add(sub, c);
        c.gridy = 2;
        revealButton.setFont(Palette.TITLE.deriveFont(15f));
        p.add(revealButton, c);
        return p;
    }

    private JComponent createActionPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(3, 0, 3, 0);
        c.weightx = 1;
        JLabel title = new JLabel("Actions");
        title.setFont(Palette.BIG);
        p.add(title, c);
        produceButton.setToolTipText("Phase 1: every player draws 1 resource; you also draw for Cities/Metropolises.");
        buildButton.setToolTipText("Build the card selected in the market (pay its cost).");
        tradeButton.setToolTipText("Trade once per turn with one other player (any ratio).");
        endTurnButton.setToolTipText("Pass the turn to the next player clockwise.");
        p.add(produceButton, c);
        p.add(buildButton, c);
        p.add(tradeButton, c);
        p.add(endTurnButton, c);
        infoArea.setEditable(false);
        infoArea.setLineWrap(true);
        infoArea.setWrapStyleWord(true);
        infoArea.setFont(Palette.BODY);
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.insets = new Insets(10, 0, 0, 0);
        JScrollPane infoScroll = new JScrollPane(infoArea);
        infoScroll.setBorder(BorderFactory.createTitledBorder("Details"));
        p.add(infoScroll, c);
        p.setPreferredSize(new Dimension(250, 300));
        return p;
    }

    /**
     * Redraws the table.
     *
     * @param engine          running game (read only)
     * @param viewer          player whose hand may be shown, or {@code null}
     * @param humanCanAct     true if a human is active and the screen belongs to them
     * @param handoverPending true if the screen must be handed over first
     */
    void refresh(GameEngine engine, Player viewer, boolean humanCanAct, boolean handoverPending) {
        GameState s = engine.getState();
        Player active = s.getActivePlayer();
        turnLabel.setText("Turn " + s.getTurnNumber() + "  •  " + active.getName() + " (" + active.getKind() + ")  •  "
                + s.getPhase());
        decksLabel.setText("Resource deck " + s.getResourceDeck().size() + " / discard " + s.getResourceDiscard().size()
                + "   •   Building deck " + s.getBuildingDeck().size()
                + "   •   Event deck " + s.getEventDeck().size() + " / discard " + s.getEventDiscard().size()
                + "   •   Metropolis side " + s.getMetropolisSide() + "   •   First to " + GameState.WINNING_POINTS + " VP on their turn wins");
        hintLabel.setText(hint(s, humanCanAct, handoverPending));

        // market
        Set<String> affordable = humanCanAct ? Set.copyOf(engine.getAffordableCardIds()) : Set.of();
        if (selectedCardId != null && s.findInMarket(selectedCardId).isEmpty()
                && s.findInMetropolisSupply(selectedCardId).isEmpty()) {
            selectedCardId = null;
        }
        cardViews.clear();
        marketRow.removeAll();
        for (BuildingCard c : s.getMarket()) {
            marketRow.add(cardView(c, affordable));
        }
        if (s.getMarket().isEmpty()) {
            marketRow.add(note("The building deck is used up."));
        }
        metropolisRow.removeAll();
        List<Metropolis> supply = s.getMetropolisSupply();
        if (supply.isEmpty()) {
            metropolisRow.add(note("All metropolises built."));
        } else if (s.getMetropolisSide() == MetropolisSide.A) {
            metropolisRow.add(cardView(supply.get(0), affordable));
            metropolisRow.add(note("× " + supply.size()));
        } else {
            for (Metropolis m : supply) {
                metropolisRow.add(cardView(m, affordable));
            }
        }

        // players
        playersBox.removeAll();
        for (Player p : s.getPlayers()) {
            TableauPanel tp = new TableauPanel(s, p);
            tp.setAlignmentX(Component.LEFT_ALIGNMENT);
            playersBox.add(tp);
            playersBox.add(Box.createVerticalStrut(4));
        }

        handView.show(viewer, handoverPending ? null : viewer, active);

        boolean action = humanCanAct && s.getPhase() == TurnPhase.ACTION;
        produceButton.setEnabled(humanCanAct && s.getPhase() == TurnPhase.PRODUCTION);
        buildButton.setEnabled(action);
        tradeButton.setEnabled(action && !s.isTradeUsed());
        endTurnButton.setEnabled(action);

        infoArea.setText(details(engine, humanCanAct));
        infoArea.setCaretPosition(0);

        if (handoverPending) {
            handoverLabel.setText("Pass the computer to " + active.getName());
            revealButton.setText("I am " + active.getName() + " — show my hand");
            centerCards.show(center, "handover");
        } else {
            centerCards.show(center, "board");
        }
        revalidate();
        repaint();
    }

    private CardComponent cardView(Card c, Set<String> affordable) {
        CardComponent view = new CardComponent(c, this::select, card -> {
            select(card);
            if (buildButton.isEnabled()) {
                commands.build(card.getId());
            }
        });
        view.setAffordable(affordable.contains(c.getId()));
        view.setSelected(c.getId().equals(selectedCardId));
        cardViews.add(view);
        return view;
    }

    private void select(Card card) {
        selectedCardId = card.getId();
        for (CardComponent v : cardViews) {
            v.setSelected(v.getCard().getId().equals(selectedCardId));
        }
    }

    String getSelectedCardId() {
        return selectedCardId;
    }

    void setSelectedCardId(String id) {
        selectedCardId = id;
    }

    private static JLabel note(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.WHITE);
        return l;
    }

    private static String hint(GameState s, boolean humanCanAct, boolean handoverPending) {
        Player active = s.getActivePlayer();
        if (s.isGameOver()) {
            return s.getWinner().map(w -> w.getName() + " won the game! Start a new game from the Game menu.").orElse("Game over.");
        }
        if (handoverPending) {
            return "Waiting for " + active.getName() + " to take over the screen.";
        }
        if (!humanCanAct) {
            return active.getName() + " (computer) is playing…";
        }
        if (s.getPhase() == TurnPhase.PRODUCTION) {
            return "Your turn, " + active.getName() + ": click “1. Produce resources”.";
        }
        return "Trade once and build as often as you can pay, then click “End turn”. Green cards are affordable.";
    }

    private static String details(GameEngine engine, boolean humanCanAct) {
        GameState s = engine.getState();
        Player active = s.getActivePlayer();
        StringBuilder sb = new StringBuilder();
        int roads = active.getTableau().getRoadCount();
        int rate = engine.getExchangeRate(active);
        sb.append("Road exchange: ").append(rate == 0 ? "none" : rate + ":1 (" + roads + " road" + (roads == 1 ? "" : "s") + ")")
                .append(s.isExchangeUsed() ? " — used this turn" : " — available").append('\n');
        sb.append("Trade: ").append(s.isTradeUsed() ? "used this turn" : "available").append('\n');
        sb.append("Hand limit for the Robber: ").append(active.getHandLimit()).append('\n');
        sb.append("Production bonus on own turn: +").append(active.getTableau().getProductionBonus()).append("\n\n");
        sb.append("Building costs:\n");
        sb.append("  Road: 1 Brick, 1 Wood\n  Settlement: 1 Brick, 1 Wood, 1 Wool, 1 Grain (1 VP, reveals event)\n")
                .append("  City: 2 Grain, 3 Ore (on a Settlement, 2 VP)\n  Metropolis: 3 Wool, 1 Ore (on a City, 3 VP)\n")
                .append("  Knight: 1 Wool, 1 Grain, 1 Ore\n");
        if (s.isGameOver()) {
            sb.append("\nThe game is over. Use Game ▸ New game to play again.");
        } else if (!humanCanAct) {
            sb.append("\nActions are disabled until the active human player is in front of the screen.");
        }
        return sb.toString();
    }

    /** Bottom strip: the private hand of the player in front of the screen. */
    private static final class HandView extends JPanel {
        private Player shown;
        private String caption = "";

        HandView() {
            setPreferredSize(new Dimension(600, 74));
            setBackground(new Color(0x1E2E24));
        }

        void show(Player viewer, Player visible, Player active) {
            this.shown = visible;
            if (visible == null) {
                caption = viewer == null && active.isHuman()
                        ? "Hand hidden until " + active.getName() + " takes over the screen."
                        : "Hands are hidden while the computer plays.";
            } else {
                caption = visible.getName() + "'s hand (" + visible.getHandSize() + " cards" + ")";
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                CardPainter.prepare(g2);
                g2.setColor(Color.WHITE);
                g2.setFont(Palette.TITLE);
                g2.drawString(caption, 10, 18);
                if (shown == null) {
                    return;
                }
                int x = 10;
                for (ResourceType t : ResourceType.values()) {
                    int n = shown.count(t);
                    g2.setColor(Palette.of(t));
                    g2.fillRoundRect(x, 26, 104, 40, 10, 10);
                    g2.setColor(Palette.textOn(Palette.of(t)));
                    g2.setFont(Palette.BIG);
                    g2.drawString(String.valueOf(n), x + 8, 54);
                    g2.setFont(Palette.TITLE.deriveFont(Font.PLAIN));
                    g2.drawString(t.getDisplayName(), x + 36, 52);
                    x += 112;
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
