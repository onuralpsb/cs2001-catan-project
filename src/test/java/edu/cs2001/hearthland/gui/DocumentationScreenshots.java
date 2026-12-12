package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.logic.GameEngine;
import edu.cs2001.hearthland.logic.TestFixtures;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.persistence.GameFileStore;
import edu.cs2001.hearthland.tools.DemoPositions;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;

/**
 * Developer tool (not a test): renders the real Swing components into PNG files for the report.
 * Usage: {@code mvn -q test-compile exec:java} is not required; run the main method from the IDE or
 * with the classpath printed by Maven. Output folder: first argument (default docs/screenshots).
 */
public final class DocumentationScreenshots {

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "docs/screenshots");
        out.mkdirs();
        int status = 0;
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    render(out);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            status = 1;
        }
        System.exit(status);
    }

    private static void render(File out) throws Exception {
        edu.cs2001.hearthland.app.Main.installLookAndFeel();
        ScriptedUiDialogs dialogs = new ScriptedUiDialogs();
        MainFrame frame = new MainFrame(dialogs, new GameFileStore());
        frame.setSize(1400, 940);
        frame.setBotDelayMs(1_000_000);
        save(frame.getContentPane(), new File(out, "01-welcome.png"));

        GameState state = DemoPositions.play(DemoPositions.setup(
                List.of("Onur", "Çağrı", "Bot Ayla", "Bot Kerem"), 2, MetropolisSide.A, 2026L), 14, 0, true);
        frame.openState(state, new Random(5), null);
        frame.revealHand();
        String affordable = frame.getSession().getEngine().getAffordableCardIds().stream().findFirst().orElse(null);
        frame.getTable().setSelectedCardId(affordable);
        frame.revealHand();
        save(frame.getContentPane(), new File(out, "02-table.png"));
        // the same table at the frame's minimum size: the layout managers must reflow, not clip
        resize(frame, 1000, 700);
        save(frame.getContentPane(), new File(out, "12-minimum-size.png"));
        resize(frame, 1400, 940);
        frame.selectTab(1);
        save(frame.getContentPane(), new File(out, "03-players.png"));
        frame.selectTab(2);
        save(frame.getContentPane(), new File(out, "04-log.png"));
        frame.selectTab(3);
        save(frame.getContentPane(), new File(out, "05-rules.png"));
        frame.selectTab(0);

        // handover screen at the start of the second human's turn
        GameState hand = DemoPositions.play(DemoPositions.setup(
                List.of("Onur", "Çağrı", "Bot Ayla"), 2, MetropolisSide.B, 77L), 5, 1, false);
        frame.openState(hand, new Random(3), null);
        save(frame.getContentPane(), new File(out, "06-handover.png"));

        SetupDialog setup = new SetupDialog(frame);
        setup.names[0].setText("Onur");
        setup.names[1].setText("");
        setup.names[2].setText("Onur");
        setup.seedField.setText("12a");
        try {
            setup.readSetup();
        } catch (IllegalArgumentException e) {
            setErrorText(setup, e.getMessage());
        }
        saveDialog(setup, new File(out, "07-setup-validation.png"));

        // build dialog showing the road exchange
        GameState b = TestFixtures.newState(4, MetropolisSide.A, 11);
        TestFixtures.startActionPhaseWithEmptyHands(b);
        String city = TestFixtures.ensureInMarket(b, BuildingType.CITY);
        TestFixtures.give(b, b.getPlayers().get(0), edu.cs2001.hearthland.model.ResourceBundle.of(
                ResourceType.GRAIN, 1, ResourceType.ORE, 3, ResourceType.WOOL, 4));
        frame.openState(b, new Random(1), null);
        GameEngine engine = frame.getSession().getEngine();
        BuildingCard card = b.findInMarket(city).orElseThrow();
        BuildDialog bd = new BuildDialog(frame, engine, card);
        bd.useExchange.setSelected(true);
        bd.giveBox.setSelectedItem(ResourceType.WOOL);
        bd.receiveBox.setSelectedItem(ResourceType.GRAIN);
        bd.updateStatus();
        saveDialog(bd, new File(out, "08-build-exchange.png"));
        bd.useExchange.setSelected(false);
        bd.updateStatus();
        saveDialog(bd, new File(out, "09-build-rejected.png"));

        TradeDialog td = new TradeDialog(frame, engine);
        td.givePicker.setValue(ResourceType.WOOL, 2);
        td.receivePicker.setValue(ResourceType.WOOL, 1);
        td.updateStatus();
        saveDialog(td, new File(out, "10-trade-invalid.png"));
        td.receivePicker.setValue(ResourceType.WOOL, 0);
        td.receivePicker.setValue(ResourceType.BRICK, 1);
        td.updateStatus();
        saveDialog(td, new File(out, "11-trade-valid.png"));

        // result screen: a computer-only game played to the end, shown with the real button labels
        GameState finished = DemoPositions.playToEnd(DemoPositions.setup(
                List.of("Onur", "Çağrı", "Bot Ayla", "Bot Kerem"), 1, MetropolisSide.A, 2026L));
        frame.openState(finished, new Random(1), null);
        save(frame.getContentPane(), new File(out, "13-game-over-table.png"));
        javax.swing.JOptionPane result = new javax.swing.JOptionPane(MainFrame.standingsText(finished),
                javax.swing.JOptionPane.INFORMATION_MESSAGE, javax.swing.JOptionPane.DEFAULT_OPTION, null,
                SwingUiDialogs.GAME_OVER_OPTIONS.clone(), SwingUiDialogs.GAME_OVER_OPTIONS[0]);
        saveDialog(result.createDialog(frame, "Game over"), new File(out, "14-result-screen.png"));
        System.out.println("Screenshots written to " + out.getAbsolutePath());
    }

    private static void setErrorText(SetupDialog d, String message) {
        try {
            var f = SetupDialog.class.getDeclaredField("errorLabel");
            f.setAccessible(true);
            ((javax.swing.JLabel) f.get(d)).setText("<html>" + SwingUiDialogs.escape(message).replace("\n", "<br>") + "</html>");
            d.pack();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void saveDialog(JDialog d, File file) throws Exception {
        d.pack();
        save(d.getContentPane(), file);
    }

    static void save(Container c, File file) throws Exception {
        Component root = c;
        if (root.getWidth() == 0) {
            root.setSize(root.getPreferredSize());
        }
        layout(c);
        BufferedImage img = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        root.printAll(g);
        g.dispose();
        ImageIO.write(img, "png", file);
    }

    private static void resize(MainFrame frame, int width, int height) {
        frame.setSize(width, height);
        frame.doLayout();
        frame.getRootPane().doLayout();
    }

    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container cc) {
                layout(cc);
            }
        }
    }
}
