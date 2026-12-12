package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.logic.GameFactory;
import edu.cs2001.catan.logic.GameListener;
import edu.cs2001.catan.logic.GameSession;
import edu.cs2001.catan.logic.GameSetup;
import edu.cs2001.catan.logic.MapLayout;
import edu.cs2001.catan.logic.PlayerSpec;
import edu.cs2001.catan.logic.ai.ComputerAgent;
import edu.cs2001.catan.logic.ai.ComputerTurnPlanner;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerAgent;
import edu.cs2001.catan.model.TradeOffer;
import edu.cs2001.catan.model.TurnPhase;
import edu.cs2001.catan.persistence.GameFileStore;
import edu.cs2001.catan.persistence.SaveFormatException;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;

/**
 * Main window. Owns the current {@link GameSession}, turns user input into engine calls,
 * drives computer turns with a Swing {@link Timer}, and saves/loads with {@link SwingWorker}
 * so file access never blocks the event-dispatch thread.
 */
public final class MainFrame extends JFrame implements GameCommands {

    static final String CMD_NEW = "new";
    static final String CMD_OPEN = "open";
    static final String CMD_SAVE = "save";
    static final String CMD_SAVE_AS = "saveAs";
    static final String CMD_EXIT = "exit";
    static final String CMD_RULES = "rules";
    static final String CMD_ABOUT = "about";

    static final String APP_NAME = "Catan";
    private static final String TEAM = "Onur Alp Sabuncu (230201045) · Çağrı Oyar (230201017)";

    private final UiDialogs dialogs;
    private final GameFileStore store;
    private final ComputerTurnPlanner planner = new ComputerTurnPlanner();
    private final PlayerAgent computerAgent = new ComputerAgent();
    private PlayerAgent humanAgent;

    private final CardLayout rootCards = new CardLayout();
    private final JPanel root = new JPanel(rootCards);
    private final JTabbedPane tabs = new JTabbedPane();
    private final BoardPanel board = new BoardPanel(this);
    private final ControlPanel controls = new ControlPanel(this);
    private final PlayersPanel playersPanel;
    private final LogPanel logPanel = new LogPanel();
    private final JLabel statusBar = new JLabel(" ");
    private final JMenuItem saveItem = new JMenuItem("Save");
    private final JMenuItem saveAsItem = new JMenuItem("Save As…");

    private GameSession session;
    private Player viewer;
    private boolean handoverPending;
    private boolean busy;
    private boolean gameOverAnnounced;
    private BuildingType placing;
    private int botDelayMs = 650;
    private final Timer botTimer;

    public MainFrame(UiDialogs dialogs, GameFileStore store) {
        super(APP_NAME);
        this.dialogs = dialogs;
        this.store = store;
        this.playersPanel = new PlayersPanel(dialogs);
        this.humanAgent = new SwingHumanAgent(this, dialogs, () -> viewer, this::setViewer);
        this.botTimer = new Timer(botDelayMs, e -> computerStep());
        botTimer.setRepeats(false);

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowCloseHandler());
        setJMenuBar(createMenuBar());

        JPanel table = new JPanel(new BorderLayout());
        table.add(board, BorderLayout.CENTER);
        JScrollPane side = new JScrollPane(controls, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        side.setBorder(BorderFactory.createEmptyBorder());
        side.getVerticalScrollBar().setUnitIncrement(16);
        side.setPreferredSize(new Dimension(320, 700));
        table.add(side, BorderLayout.EAST);

        tabs.addTab("Board", table);
        tabs.addTab("Players", playersPanel);
        tabs.addTab("Game log", logPanel);
        tabs.addTab("Rules", new RulesPanel());
        tabs.setMnemonicAt(0, KeyEvent.VK_1);
        tabs.setMnemonicAt(1, KeyEvent.VK_2);
        tabs.setMnemonicAt(2, KeyEvent.VK_3);
        tabs.setMnemonicAt(3, KeyEvent.VK_4);

        root.add(createWelcomePanel(), "welcome");
        root.add(tabs, "game");
        statusBar.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(root, BorderLayout.CENTER);
        getContentPane().add(statusBar, BorderLayout.SOUTH);
        setMinimumSize(new Dimension(1000, 700));
        setPreferredSize(new Dimension(1280, 860));
        pack();
        setLocationRelativeTo(null);
        updateMenus();
    }

    // =============================================================================
    // Construction helpers
    // =============================================================================

    private JMenuBar createMenuBar() {
        MenuActionHandler handler = new MenuActionHandler();
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenu game = new JMenu("Game");
        game.setMnemonic(KeyEvent.VK_G);
        game.add(item("New game…", CMD_NEW, KeyStroke.getKeyStroke(KeyEvent.VK_N, shortcut), handler));
        game.add(item("Open…", CMD_OPEN, KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcut), handler));
        configure(saveItem, CMD_SAVE, KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcut), handler);
        configure(saveAsItem, CMD_SAVE_AS, KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcut | InputEvent.SHIFT_DOWN_MASK), handler);
        game.add(saveItem);
        game.add(saveAsItem);
        game.addSeparator();
        game.add(item("Exit", CMD_EXIT, KeyStroke.getKeyStroke(KeyEvent.VK_Q, shortcut), handler));
        JMenu help = new JMenu("Help");
        help.setMnemonic(KeyEvent.VK_H);
        help.add(item("Rules", CMD_RULES, KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), handler));
        help.add(item("About", CMD_ABOUT, null, handler));
        JMenuBar bar = new JMenuBar();
        bar.add(game);
        bar.add(help);
        return bar;
    }

    private static JMenuItem item(String text, String cmd, KeyStroke key, ActionListener l) {
        JMenuItem i = new JMenuItem(text);
        configure(i, cmd, key, l);
        return i;
    }

    private static void configure(JMenuItem i, String cmd, KeyStroke key, ActionListener l) {
        i.setActionCommand(cmd);
        if (key != null) {
            i.setAccelerator(key);
        }
        i.addActionListener(l);
    }

    private JPanel createWelcomePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Palette.SEA_DARK);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(8, 8, 8, 8);
        JLabel title = new JLabel(APP_NAME, SwingConstants.CENTER);
        title.setFont(new Font(Font.SERIF, Font.BOLD, 56));
        title.setForeground(Palette.ACCENT);
        p.add(title, c);
        JLabel sub = new JLabel("<html><center>Settle a hexagonal island for 3–4 players: roll the dice, collect resources,"
                + "<br>trade and build roads, settlements and cities. First to 10 victory points on their turn wins.</center></html>",
                SwingConstants.CENTER);
        sub.setForeground(Color.WHITE);
        sub.setFont(Palette.TITLE.deriveFont(15f));
        p.add(sub, c);
        MenuActionHandler handler = new MenuActionHandler();
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        for (String[] b : new String[][]{{"New game", CMD_NEW}, {"Open saved game", CMD_OPEN}, {"Read the rules", CMD_RULES}}) {
            JButton button = new JButton(b[0]);
            button.setActionCommand(b[1]);
            button.addActionListener(handler);
            button.setFont(Palette.TITLE.deriveFont(15f));
            buttons.add(button);
        }
        p.add(buttons, c);
        JLabel team = new JLabel("CS2001 Object Oriented Programming — Topic 50 — " + TEAM, SwingConstants.CENTER);
        team.setForeground(new Color(0xC9D8E2));
        c.insets = new Insets(40, 8, 8, 8);
        p.add(team, c);
        return p;
    }

    // =============================================================================
    // Private inner event handlers
    // =============================================================================

    /** Handles menu items and welcome-screen buttons (private inner ActionListener class). */
    private final class MenuActionHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (e.getActionCommand()) {
                case CMD_NEW -> runAfterUnsavedCheck(MainFrame.this::startNewGameFromDialog);
                case CMD_OPEN -> runAfterUnsavedCheck(MainFrame.this::openFromDialog);
                case CMD_SAVE -> save(null);
                case CMD_SAVE_AS -> saveAs(null);
                case CMD_EXIT -> requestExit();
                case CMD_RULES -> showRules();
                case CMD_ABOUT -> dialogs.info(MainFrame.this, "About " + APP_NAME,
                        APP_NAME + " 1.0 — CS2001 term project (Topic 50).\n" + TEAM
                                + "\nJava " + System.getProperty("java.version") + ", Swing GUI, no external libraries.");
                default -> throw new IllegalStateException("Unknown command " + e.getActionCommand());
            }
        }
    }

    /** Refreshes every view after the engine reports a change (private inner GameListener). */
    private final class EngineChangeHandler implements GameListener {
        @Override
        public void gameChanged(GameState state) {
            refreshViews();
        }
    }

    /** Asks about unsaved changes before the window closes. */
    private final class WindowCloseHandler extends WindowAdapter {
        @Override
        public void windowClosing(WindowEvent e) {
            requestExit();
        }
    }

    // =============================================================================
    // Game lifecycle
    // =============================================================================

    private void startNewGameFromDialog() {
        Optional<GameSetup> setup = new SetupDialog(this).showDialog();
        setup.ifPresent(this::startNewGame);
    }

    /** Creates and shows a new game (also used by tests). */
    void startNewGame(GameSetup setup) {
        Random random = setup.seed() == null ? new Random() : new Random(setup.seed());
        GameState state;
        try {
            state = GameFactory.newGame(setup, random);
        } catch (IllegalArgumentException e) {
            dialogs.error(this, "Invalid setup", e.getMessage());
            return;
        }
        install(state, random, null);
        session.markDirty();
        setStatus("New game started. " + state.getActivePlayer().getName() + " places first.", false);
        afterAction();
    }

    /** Shows an existing state, e.g. a prepared demonstration position (tests and tools). */
    void openState(GameState state, Random random, Path file) {
        install(state, random, file);
        afterAction();
    }

    /** Selects a tab by index (tools that render documentation screenshots). */
    void selectTab(int index) {
        tabs.setSelectedIndex(index);
    }

    private void install(GameState state, Random random, Path file) {
        botTimer.stop();
        session = new GameSession(state, random, this::agentFor, file);
        session.getEngine().addListener(new EngineChangeHandler());
        gameOverAnnounced = state.isGameOver();
        viewer = state.getHumanCount() == 1
                ? state.getPlayers().stream().filter(Player::isHuman).findFirst().orElse(null) : null;
        handoverPending = false;
        placing = null;
        rootCards.show(root, "game");
        tabs.setSelectedIndex(0);
        updateMenus();
        refreshViews();
    }

    private PlayerAgent agentFor(Player p) {
        return p.isHuman() ? humanAgent : computerAgent;
    }

    /** Decides what happens next: computer step, handover screen, or game-over message. */
    private void afterAction() {
        if (session == null) {
            return;
        }
        GameState s = session.getState();
        if (s.isGameOver()) {
            botTimer.stop();
            handoverPending = false;
            placing = null;
            refreshViews();
            announceGameOver();
            return;
        }
        Player active = s.getActivePlayer();
        if (!active.isHuman()) {
            handoverPending = false;
            placing = null;
            refreshViews();
            botTimer.setInitialDelay(botDelayMs);
            botTimer.restart();
            return;
        }
        if (s.getHumanCount() > 1 && viewer != active) {
            handoverPending = true;
        }
        refreshViews();
    }

    /** One action of a computer player (runs on the EDT from the Swing timer). */
    private void computerStep() {
        if (session == null || session.getState().isGameOver() || session.getState().getActivePlayer().isHuman()) {
            return;
        }
        GameEngine engine = session.getEngine();
        Player viewerBefore = viewer;
        try {
            setStatus(planner.step(engine), false);
        } catch (GameRuleException | IllegalStateException e) {
            // should not happen: the planner only uses legal places; finish the turn safely
            setStatus("Computer move rejected: " + e.getMessage(), true);
            try {
                if (engine.getState().getPhase() == TurnPhase.ACTION) {
                    engine.endTurn();
                }
            } catch (GameRuleException inner) {
                setStatus("The computer player could not finish its turn: " + inner.getMessage(), true);
            }
        }
        if (viewer != viewerBefore && session.getState().getHumanCount() > 1) {
            viewer = null; // a human decided during the computer's turn; hide hands again
        }
        afterAction();
    }

    private void announceGameOver() {
        if (gameOverAnnounced) {
            return;
        }
        gameOverAnnounced = true;
        GameState s = session.getState();
        UiDialogs.GameOverChoice choice = dialogs.gameOver(this, standingsText(s));
        switch (choice) {
            case PLAY_AGAIN -> {
                GameSetup rematch = rematchSetup(s);
                SwingUtilities.invokeLater(() -> runAfterUnsavedCheck(() -> startNewGame(rematch)));
            }
            case NEW_GAME -> SwingUtilities.invokeLater(() -> runAfterUnsavedCheck(this::startNewGameFromDialog));
            case CLOSE -> setStatus("Game over. The final board stays visible; use Game ▸ New game to play again.", false);
        }
    }

    /** Winner and final standings with all points revealed, highest first (the result screen). */
    static String standingsText(GameState s) {
        List<Player> ranking = new ArrayList<>(s.getPlayers());
        ranking.sort(Comparator.comparingInt(s::getTotalVictoryPoints).reversed());
        StringBuilder sb = new StringBuilder();
        sb.append(s.getWinner().map(Player::getName).orElse("?")).append(" wins in turn ")
                .append(s.getTurnNumber()).append("!\n\nFinal standings (victory point cards revealed):\n");
        int place = 1;
        for (Player p : ranking) {
            sb.append(place++).append(". ").append(p.getName()).append(" — ").append(s.getTotalVictoryPoints(p)).append(" VP");
            if (p.getHiddenVictoryPoints() > 0) {
                sb.append(" (incl. ").append(p.getHiddenVictoryPoints()).append(" from cards)");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Same names and controllers on a new random map. */
    static GameSetup rematchSetup(GameState finished) {
        List<PlayerSpec> players = finished.getPlayers().stream()
                .map(p -> new PlayerSpec(p.getName(), p.getKind())).toList();
        return new GameSetup(players, MapLayout.RANDOM, null);
    }

    // =============================================================================
    // GameCommands (control panel and board)
    // =============================================================================

    @Override
    public void rollDice() {
        if (!humanMayAct()) {
            return;
        }
        try {
            int total = session.getEngine().rollDice();
            setStatus("You rolled " + total + "." + (total == 7 ? " Move the robber." : ""), false);
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    @Override
    public void chooseBuild(BuildingType type) {
        if (!humanMayAct()) {
            return;
        }
        GameEngine engine = session.getEngine();
        GameState s = session.getState();
        Player me = s.getActivePlayer();
        String problem = null;
        if (s.getPhase() != TurnPhase.ACTION) {
            problem = "Roll the dice before building.";
        } else if (engine.piecesLeft(me, type) == 0) {
            problem = "You have no " + type.getDisplayName().toLowerCase() + " pieces left.";
        } else if (!(type == BuildingType.ROAD && s.getFreeRoads() > 0) && !me.canAfford(type.getCost())) {
            problem = "A " + type.getDisplayName().toLowerCase() + " costs " + type.getCost() + ". You are missing "
                    + me.getHand().missing(type.getCost()) + ".";
        } else if (engine.legalLocations(type).isEmpty()) {
            problem = switch (type) {
                case ROAD -> "There is no free path connected to your network.";
                case SETTLEMENT -> "No intersection touches your roads and keeps the distance rule. Build roads first.";
                case CITY -> "You have no settlement to upgrade.";
            };
        }
        if (problem != null) {
            setStatus(problem, true);
            dialogs.error(this, "Cannot build a " + type.getDisplayName().toLowerCase(), problem);
            return;
        }
        placing = type;
        setStatus("Click a highlighted place for your " + type.getDisplayName().toLowerCase() + ".", false);
        refreshViews();
    }

    @Override
    public void cancelPlacement() {
        placing = null;
        setStatus("Placement cancelled.", false);
        refreshViews();
    }

    @Override
    public void boardClicked(int id) {
        if (!humanMayAct()) {
            return;
        }
        GameEngine engine = session.getEngine();
        TurnPhase phase = session.getState().getPhase();
        try {
            switch (board.getMode()) {
                case SETTLEMENT -> {
                    if (phase == TurnPhase.SETUP_SETTLEMENT) {
                        engine.placeSetupSettlement(id);
                    } else {
                        engine.build(BuildingType.SETTLEMENT, id);
                    }
                    setStatus("Settlement placed.", false);
                }
                case ROAD -> {
                    if (phase == TurnPhase.SETUP_ROAD) {
                        engine.placeSetupRoad(id);
                    } else {
                        engine.build(BuildingType.ROAD, id);
                    }
                    setStatus("Road placed.", false);
                }
                case CITY -> {
                    engine.build(BuildingType.CITY, id);
                    setStatus("City built.", false);
                }
                case ROBBER -> {
                    Optional<Player> victim = chooseVictim(engine.robberVictims(id));
                    if (victim == null) {
                        setStatus("Choose a player to steal from.", true);
                        return;
                    }
                    engine.moveRobber(id, victim.orElse(null));
                    setStatus("Robber moved" + victim.map(v -> "; you stole a card from " + v.getName()).orElse("") + ".", false);
                }
                case NONE -> {
                    return;
                }
            }
            placing = null;
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    /**
     * @return empty if there is nobody to steal from, the chosen player, or {@code null} if the
     *         user cancelled the choice
     */
    private Optional<Player> chooseVictim(List<Player> victims) {
        if (victims.isEmpty()) {
            return Optional.empty();
        }
        if (victims.size() == 1) {
            return Optional.of(victims.get(0));
        }
        List<String> names = victims.stream().map(p -> p.getName() + " (" + p.getHandSize() + " cards)").toList();
        Optional<String> chosen = dialogs.choose(this, "Steal a card", "Choose the player to steal one random card from:", names);
        if (chosen.isEmpty()) {
            return null;
        }
        return Optional.of(victims.get(names.indexOf(chosen.get())));
    }

    @Override
    public void buyDevelopmentCard() {
        if (!humanMayAct()) {
            return;
        }
        try {
            DevelopmentCard card = session.getEngine().buyDevelopmentCard();
            setStatus("You bought: " + card.getName() + ".", false);
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    @Override
    public void playDevelopmentCard() {
        if (!humanMayAct()) {
            return;
        }
        if (session.getState().getActivePlayer().getDevelopmentCards().isEmpty()) {
            dialogs.error(this, "No development cards", "You have no development cards to play.");
            return;
        }
        Optional<DevelopmentCardDialog.Play> play = new DevelopmentCardDialog(this, session.getEngine()).showDialog();
        if (play.isEmpty()) {
            setStatus("Cancelled.", false);
            return;
        }
        performPlay(play.get().cardId(), play.get().choice());
    }

    /** Plays a card with the given choices (separated for tests). */
    void performPlay(String cardId, edu.cs2001.catan.model.DevCardChoice choice) {
        try {
            session.getEngine().playDevelopmentCard(cardId, choice);
            setStatus("Development card played.", false);
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    @Override
    public void tradeWithPlayer() {
        if (!humanMayAct()) {
            return;
        }
        Optional<TradeOffer> offer = new TradeDialog(this, session.getEngine()).showDialog();
        if (offer.isEmpty()) {
            setStatus("Trade cancelled.", false);
            return;
        }
        performTrade(offer.get());
    }

    /** Sends a composed trade to the partner (separated for tests). */
    void performTrade(TradeOffer offer) {
        try {
            String partner = offer.partner().getName();
            if (session.getEngine().proposeTrade(offer)) {
                setStatus("Trade with " + partner + " completed.", false);
            } else {
                setStatus(partner + " declined the trade.", false);
                dialogs.info(this, "Trade declined", partner + " declined your offer.");
            }
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    @Override
    public void tradeWithBank() {
        if (!humanMayAct()) {
            return;
        }
        Optional<BankTradeDialog.BankTrade> trade = new BankTradeDialog(this, session.getEngine()).showDialog();
        if (trade.isEmpty()) {
            setStatus("Trade cancelled.", false);
            return;
        }
        performBankTrade(trade.get().give(), trade.get().receive());
    }

    /** Trades with the bank (separated for tests). */
    void performBankTrade(edu.cs2001.catan.model.ResourceType give, edu.cs2001.catan.model.ResourceType receive) {
        try {
            int rate = session.getEngine().bankRate(give);
            session.getEngine().bankTrade(give, receive);
            setStatus("Traded " + rate + " " + give + " for 1 " + receive + ".", false);
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    @Override
    public void endTurn() {
        if (!humanMayAct()) {
            return;
        }
        try {
            session.getEngine().endTurn();
            placing = null;
            setStatus("Turn ended. Next: " + session.getState().getActivePlayer().getName() + ".", false);
        } catch (GameRuleException e) {
            showRuleError(e);
        }
        finishHumanAction();
    }

    @Override
    public void revealHand() {
        if (session == null) {
            return;
        }
        viewer = session.getState().getActivePlayer();
        handoverPending = false;
        refreshViews();
    }

    private boolean humanMayAct() {
        if (session == null || busy) {
            return false;
        }
        GameState s = session.getState();
        if (s.isGameOver()) {
            dialogs.error(this, "Game over", "The game is over. Start a new game from the Game menu.");
            return false;
        }
        return s.getActivePlayer().isHuman() && !handoverPending;
    }

    /** After a human action: hand the screen back to the active player if someone else decided. */
    private void finishHumanAction() {
        GameState s = session.getState();
        Player active = s.getActivePlayer();
        if (!s.isGameOver() && active.isHuman() && s.getHumanCount() > 1 && viewer != null && viewer != active
                && !s.getPhase().isSetup() && s.getPhase() != TurnPhase.ROLL) {
            setViewer(null);
            dialogs.handover(this, active.getName(), "Return the computer to " + active.getName() + " to continue the turn.");
            viewer = active;
        }
        afterAction();
    }

    private void showRuleError(GameRuleException e) {
        setStatus(e.getMessage(), true);
        dialogs.error(this, "Not allowed", e.getMessage());
    }

    // =============================================================================
    // Saving and loading
    // =============================================================================

    /** Runs {@code action} after the user saved or discarded unsaved changes; cancel aborts. */
    void runAfterUnsavedCheck(Runnable action) {
        if (busy) {
            dialogs.error(this, "Please wait", "A file operation is still running.");
            return;
        }
        if (session == null || !session.isDirty()) {
            action.run();
            return;
        }
        switch (dialogs.askSaveChanges(this, "The current game has unsaved changes. Save them first?")) {
            case SAVE -> save(action);
            case DISCARD -> action.run();
            case CANCEL -> setStatus("Cancelled.", false);
        }
    }

    private void openFromDialog() {
        Optional<Path> file = dialogs.chooseOpenFile(this, GameFileStore.defaultDirectory());
        file.ifPresent(this::load);
    }

    /** Loads a game in the background; the current game is replaced only on success. */
    void load(Path file) {
        setBusy(true, "Loading " + file.getFileName() + "…");
        new SwingWorker<GameState, Void>() {
            @Override
            protected GameState doInBackground() throws SaveFormatException {
                return store.load(file);
            }

            @Override
            protected void done() {
                setBusy(false, null);
                try {
                    GameState loaded = get();
                    install(loaded, new Random(), file);
                    setStatus("Loaded " + file.getFileName() + ".", false);
                    afterAction();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof SaveFormatException sfe ? sfe.getMessage()
                            : "Unexpected error: " + e.getCause();
                    setStatus("Loading failed: " + msg, true);
                    dialogs.error(MainFrame.this, "Could not open saved game",
                            msg + "\n\nThe current game was not changed.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    void save(Runnable afterSuccess) {
        if (session == null) {
            dialogs.error(this, "Nothing to save", "Start or open a game first.");
            return;
        }
        Optional<Path> file = session.getFile();
        if (file.isEmpty()) {
            saveAs(afterSuccess);
        } else {
            writeInBackground(file.get(), afterSuccess);
        }
    }

    void saveAs(Runnable afterSuccess) {
        if (session == null) {
            dialogs.error(this, "Nothing to save", "Start or open a game first.");
            return;
        }
        String suggested = session.getFile().map(p -> p.getFileName().toString())
                .orElse("catan-turn" + session.getState().getTurnNumber() + "." + GameFileStore.EXTENSION);
        Optional<Path> file = dialogs.chooseSaveFile(this, GameFileStore.defaultDirectory(), suggested);
        if (file.isEmpty()) {
            setStatus("Save cancelled.", false);
            return;
        }
        writeInBackground(file.get(), afterSuccess);
    }

    private void writeInBackground(Path target, Runnable afterSuccess) {
        final String json = store.toJson(session.getState()); // snapshot on the EDT
        final GameSession saving = session;
        setBusy(true, "Saving " + target.getFileName() + "…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                store.writeJson(target, json);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false, null);
                try {
                    get();
                    saving.markSaved(target);
                    setStatus("Saved to " + target + ".", false);
                    updateTitle();
                    if (afterSuccess != null) {
                        afterSuccess.run();
                    }
                } catch (ExecutionException e) {
                    String msg = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
                    setStatus("Saving failed: " + msg, true);
                    dialogs.error(MainFrame.this, "Could not save",
                            "The game was not saved: " + msg + "\nThe previous save file (if any) is unchanged.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void requestExit() {
        runAfterUnsavedCheck(() -> {
            botTimer.stop();
            dispose();
        });
    }

    private void showRules() {
        rootCards.show(root, "game");
        tabs.setSelectedIndex(3);
    }

    // =============================================================================
    // View updates
    // =============================================================================

    private void setViewer(Player player) {
        viewer = player;
        refreshViews();
    }

    private void setBusy(boolean busy, String message) {
        this.busy = busy;
        if (busy) {
            botTimer.stop();
        } else if (session != null && !session.getState().isGameOver()
                && !session.getState().getActivePlayer().isHuman()) {
            botTimer.restart();
        }
        if (message != null) {
            setStatus(message, false);
        }
        updateMenus();
        if (session != null) {
            refreshViews();
        }
    }

    private void refreshViews() {
        if (session == null) {
            return;
        }
        GameEngine engine = session.getEngine();
        GameState s = session.getState();
        boolean humanCanAct = !busy && !handoverPending && !s.isGameOver() && s.getActivePlayer().isHuman();
        if (!humanCanAct || s.getPhase() != TurnPhase.ACTION) {
            placing = null;
        }
        BoardPanel.Mode mode = BoardPanel.Mode.NONE;
        List<Integer> targets = List.of();
        if (humanCanAct) {
            switch (s.getPhase()) {
                case SETUP_SETTLEMENT -> {
                    mode = BoardPanel.Mode.SETTLEMENT;
                    targets = engine.legalLocations(BuildingType.SETTLEMENT);
                }
                case SETUP_ROAD -> {
                    mode = BoardPanel.Mode.ROAD;
                    targets = engine.legalLocations(BuildingType.ROAD);
                }
                case MOVE_ROBBER -> {
                    mode = BoardPanel.Mode.ROBBER;
                    targets = engine.legalRobberTiles();
                }
                case ACTION -> {
                    if (s.getFreeRoads() > 0) {
                        mode = BoardPanel.Mode.ROAD;
                        targets = engine.legalLocations(BuildingType.ROAD);
                    } else if (placing != null) {
                        mode = switch (placing) {
                            case ROAD -> BoardPanel.Mode.ROAD;
                            case SETTLEMENT -> BoardPanel.Mode.SETTLEMENT;
                            case CITY -> BoardPanel.Mode.CITY;
                        };
                        targets = engine.legalLocations(placing);
                    }
                }
                default -> {
                    // ROLL and GAME_OVER: the board is not clickable
                }
            }
        }
        board.setView(s, mode, targets);
        controls.refresh(engine, viewer, humanCanAct, handoverPending, placing);
        playersPanel.setState(s);
        logPanel.setState(s);
        updateTitle();
    }

    private void updateTitle() {
        String name = session == null ? "" : " — " + session.getFile().map(p -> p.getFileName().toString()).orElse("unsaved game")
                + (session.isDirty() ? " *" : "");
        setTitle(APP_NAME + name);
    }

    private void updateMenus() {
        saveItem.setEnabled(session != null && !busy);
        saveAsItem.setEnabled(session != null && !busy);
    }

    private void setStatus(String message, boolean error) {
        statusBar.setForeground(error ? Palette.ERROR : Palette.OK);
        statusBar.setText(message);
    }

    // =============================================================================
    // Accessors for automated GUI tests
    // =============================================================================

    GameSession getSession() {
        return session;
    }

    BoardPanel getBoard() {
        return board;
    }

    ControlPanel getControls() {
        return controls;
    }

    PlayersPanel getPlayersPanel() {
        return playersPanel;
    }

    String getStatusText() {
        return statusBar.getText();
    }

    boolean isBusy() {
        return busy;
    }

    boolean isHandoverPending() {
        return handoverPending;
    }

    BuildingType getPlacing() {
        return placing;
    }

    void setBotDelayMs(int ms) {
        this.botDelayMs = ms;
    }

    void setHumanAgent(PlayerAgent agent) {
        this.humanAgent = agent;
    }
}
