package edu.cs2001.catan.gui;

import edu.cs2001.catan.logic.GameSetup;
import edu.cs2001.catan.logic.MapLayout;
import edu.cs2001.catan.logic.PlayerSpec;
import edu.cs2001.catan.model.PlayerKind;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;

/** New-game form: players, controller types, map layout and an optional seed. */
final class SetupDialog extends JDialog {

    private static final String[] DEFAULT_NAMES = {"Player 1", "Player 2", "Player 3", "Player 4"};

    final JComboBox<Integer> playerCount = new JComboBox<>(new Integer[]{3, 4});
    final JTextField[] names = new JTextField[4];
    @SuppressWarnings({"unchecked", "rawtypes"}) // Java cannot create a generic array directly
    final JComboBox<PlayerKind>[] kinds = new JComboBox[4];
    final JRadioButton standardMap = new JRadioButton("Standard map (the same balanced island every game)", true);
    final JRadioButton randomMap = new JRadioButton("Random map (tiles, numbers and harbors shuffled)");
    final JTextField seedField = new JTextField(12);
    private final JLabel errorLabel = new JLabel(" ");
    final JButton startButton = new JButton("Start game");

    private GameSetup result;

    SetupDialog(Frame owner) {
        super(owner, "New game", true);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Number of players:"), c);
        c.gridx = 1;
        playerCount.setSelectedItem(4);
        form.add(playerCount, c);

        for (int i = 0; i < 4; i++) {
            c.gridy = i + 1;
            c.gridx = 0;
            c.weightx = 0;
            form.add(new JLabel("Seat " + (i + 1) + (i == 0 ? " (places first)" : "") + ":"), c);
            names[i] = new JTextField(DEFAULT_NAMES[i], 16);
            names[i].getAccessibleContext().setAccessibleName("Name of player " + (i + 1));
            c.gridx = 1;
            c.weightx = 1;
            form.add(names[i], c);
            kinds[i] = new JComboBox<>(PlayerKind.values());
            kinds[i].setSelectedItem(i == 0 ? PlayerKind.HUMAN : PlayerKind.COMPUTER);
            c.gridx = 2;
            c.weightx = 0;
            form.add(kinds[i], c);
        }
        playerCount.addActionListener(e -> updateSeatFields());

        ButtonGroup maps = new ButtonGroup();
        maps.add(standardMap);
        maps.add(randomMap);
        c.gridx = 0;
        c.gridy = 5;
        c.gridwidth = 3;
        form.add(new JLabel("Map:"), c);
        c.gridy = 6;
        form.add(standardMap, c);
        c.gridy = 7;
        form.add(randomMap, c);

        JPanel seedRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        seedRow.add(new JLabel("Random seed (optional whole number, for a reproducible game): "));
        seedRow.add(seedField);
        c.gridy = 8;
        form.add(seedRow, c);

        errorLabel.setForeground(Palette.ERROR);
        c.gridy = 9;
        form.add(errorLabel, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        buttons.add(cancel);
        buttons.add(startButton);
        startButton.addActionListener(e -> onStart());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(startButton);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
    }

    private void updateSeatFields() {
        int n = (Integer) playerCount.getSelectedItem();
        names[3].setEnabled(n == 4);
        kinds[3].setEnabled(n == 4);
    }

    /**
     * Reads and validates the form.
     *
     * @throws IllegalArgumentException listing every problem, one per line
     */
    GameSetup readSetup() {
        List<String> errors = new ArrayList<>();
        int n = (Integer) playerCount.getSelectedItem();
        List<PlayerSpec> specs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            specs.add(new PlayerSpec(names[i].getText(), (PlayerKind) kinds[i].getSelectedItem()));
        }
        Long seed = null;
        String seedText = seedField.getText().strip();
        if (!seedText.isEmpty()) {
            try {
                seed = Long.parseLong(seedText);
            } catch (NumberFormatException e) {
                errors.add("The random seed must be a whole number (for example 12345), not '" + seedText + "'.");
            }
        }
        GameSetup setup = new GameSetup(specs, standardMap.isSelected() ? MapLayout.STANDARD : MapLayout.RANDOM, seed);
        errors.addAll(setup.validate());
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        return setup;
    }

    private void onStart() {
        try {
            result = readSetup();
            dispose();
        } catch (IllegalArgumentException e) {
            errorLabel.setText("<html>" + SwingUiDialogs.escape(e.getMessage()).replace("\n", "<br>") + "</html>");
            pack();
        }
    }

    Optional<GameSetup> showDialog() {
        setVisible(true);
        return Optional.ofNullable(result);
    }

    String getErrorText() {
        return errorLabel.getText();
    }
}
