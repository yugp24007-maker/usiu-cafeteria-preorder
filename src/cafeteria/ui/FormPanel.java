package cafeteria.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** A vertical form: each label sits above its input. Add rows with addRow(). */
public class FormPanel extends JPanel {

    private int y = 0;

    public FormPanel() {
        super(new GridBagLayout());
        setOpaque(false);
    }

    public void addRow(String label, JComponent input) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridy = y++;
        c.insets = new Insets(y == 1 ? 0 : 10, 0, 3, 0);
        add(Theme.fieldLabel(label), c);
        c.gridy = y++;
        c.insets = new Insets(0, 0, 0, 0);
        add(input, c);
    }

    /** Adds a component without a label (a checkbox, a row of buttons, a hint). */
    public void addPlain(JComponent comp, int topGap) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y++;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(topGap, 0, 0, 0);
        add(comp, c);
    }

    /** Pushes everything up; call last. */
    public void finish() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y++;
        c.weighty = 1;
        c.fill = GridBagConstraints.VERTICAL;
        add(new JPanel() {
            {
                setOpaque(false);
            }
        }, c);
    }
}
