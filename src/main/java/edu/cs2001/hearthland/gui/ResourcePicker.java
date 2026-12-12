package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceType;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.ChangeListener;

/** Five spinners (one per resource) with upper limits, producing a {@link ResourceBundle}. */
final class ResourcePicker extends JPanel {

    private final Map<ResourceType, JSpinner> spinners = new EnumMap<>(ResourceType.class);

    /** @param limits maximum per type (usually what the player owns) */
    ResourcePicker(ResourceBundle limits, int maxPerType) {
        super(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        int col = 0;
        for (ResourceType t : ResourceType.values()) {
            int max = limits == null ? maxPerType : limits.get(t);
            JSpinner sp = new JSpinner(new SpinnerNumberModel(0, 0, Math.max(0, max), 1));
            sp.getAccessibleContext().setAccessibleName(t.getDisplayName());
            ((JSpinner.DefaultEditor) sp.getEditor()).getTextField().setColumns(2);
            spinners.put(t, sp);
            JLabel label = new JLabel(t.getDisplayName() + (limits == null ? "" : " (" + max + ")"));
            label.setForeground(Palette.of(t).darker());
            c.gridx = col;
            c.gridy = 0;
            add(label, c);
            c.gridy = 1;
            add(sp, c);
            col++;
        }
    }

    ResourceBundle getBundle() {
        ResourceBundle.Builder b = ResourceBundle.builder();
        for (Map.Entry<ResourceType, JSpinner> e : spinners.entrySet()) {
            b.add(e.getKey(), (Integer) e.getValue().getValue());
        }
        return b.build();
    }

    void setValue(ResourceType type, int value) {
        spinners.get(type).setValue(value);
    }

    void addChangeListener(ChangeListener l) {
        for (JSpinner s : spinners.values()) {
            s.addChangeListener(l);
        }
    }
}
