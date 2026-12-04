package cafeteria.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Base class for the admin's Create / Read / Update / Delete screens: a table on the left, a form on the right.
 * Clicking a row loads it into the form (the same idea as the mouse-click handler we used in class).
 * Each subclass only says what its columns are and how to add, update and delete one record.
 */
public abstract class CrudPanel extends JPanel implements Refreshable {

    protected final DefaultTableModel model;
    protected final JTable table;
    protected final FormPanel form = new FormPanel();
    private final RoundedButton addButton = Theme.primaryButton("Add new");
    private final RoundedButton updateButton = Theme.darkButton("Save changes");
    private final RoundedButton deleteButton = Theme.dangerButton("Delete");
    private final RoundedButton clearButton = Theme.ghostButton("Clear form");
    private final JPanel extra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final JLabel formTitle = Theme.heading("New record");
    private final JPanel north = new JPanel();

    protected CrudPanel(String title, String subtitle, String... columns) {
        model = Theme.readOnlyModel(columns);
        table = new JTable(model);
        setLayout(new BorderLayout(18, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JLabel t = Theme.title(title);
        t.setAlignmentX(LEFT_ALIGNMENT);
        JLabel s = Theme.muted(subtitle);
        s.setAlignmentX(LEFT_ALIGNMENT);
        north.add(t);
        north.add(s);
        add(north, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        Ui.hideFirstColumn(table);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                pick();
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pick();
            }
        });
        add(Theme.scroll(table), BorderLayout.CENTER);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setPreferredSize(new Dimension(340, 100));
        card.add(formTitle, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row1.setOpaque(false);
        row1.add(addButton);
        row1.add(updateButton);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row2.setOpaque(false);
        row2.add(deleteButton);
        row2.add(clearButton);
        extra.setOpaque(false);
        row1.setAlignmentX(LEFT_ALIGNMENT);
        row2.setAlignmentX(LEFT_ALIGNMENT);
        extra.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(row1);
        buttons.add(javax.swing.Box.createVerticalStrut(8));
        buttons.add(row2);
        buttons.add(javax.swing.Box.createVerticalStrut(8));
        buttons.add(extra);
        card.add(buttons, BorderLayout.SOUTH);
        add(card, BorderLayout.EAST);

        addButton.addActionListener(e -> Ui.safe(this, () -> {
            if (add()) {
                load();
                clear();
            }
        }));
        updateButton.addActionListener(e -> {
            int id = Ui.selectedId(table);
            if (id < 0) {
                Ui.info(this, "Click a row in the table first, then change the details.");
                return;
            }
            Ui.safe(this, () -> {
                if (update(id)) {
                    load();
                }
            });
        });
        deleteButton.addActionListener(e -> {
            int id = Ui.selectedId(table);
            if (id < 0) {
                Ui.info(this, "Click a row in the table first.");
                return;
            }
            if (Ui.confirm(this, deleteQuestion(id))) {
                Ui.safe(this, () -> {
                    delete(id);
                    load();
                    clear();
                });
            }
        });
        clearButton.addActionListener(e -> {
            table.clearSelection();
            clear();
        });
    }

    /** Adds a button to the form card (for example "Reset password"). */
    protected void addExtraButton(RoundedButton b) {
        extra.add(b);
    }

    /** Adds something (such as a filter bar) under the heading. */
    protected void addToHeader(javax.swing.JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        north.add(c);
    }

    protected void setFormTitle(String text) {
        formTitle.setText(text);
    }

    private void pick() {
        int id = Ui.selectedId(table);
        if (id >= 0) {
            setFormTitle("Edit record #" + id);
            show(id);
        }
    }

    /** Fills the table; call this from load(). */
    protected void setRows(List<Object[]> rows) {
        int keep = Ui.selectedId(table);
        model.setRowCount(0);
        for (Object[] r : rows) {
            model.addRow(r);
        }
        Ui.selectById(table, keep);
    }

    private void clear() {
        setFormTitle("New record");
        resetForm();
    }

    /** Create: read the form, validate, save. Return true if saved. */
    protected abstract boolean add() throws Exception;

    /** Update the record with this id from the form. Return true if saved. */
    protected abstract boolean update(int id) throws Exception;

    /** Delete the record with this id. */
    protected abstract void delete(int id) throws Exception;

    /** Put the record with this id into the form fields. */
    protected abstract void show(int id);

    /** Empty the form fields. */
    protected abstract void resetForm();

    protected String deleteQuestion(int id) {
        return "Delete this record?";
    }
}
