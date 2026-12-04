package cafeteria.ui;

import cafeteria.dao.OrderException;
import cafeteria.util.CsvExporter;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableColumn;

/** Small helpers shared by all screens: message boxes (JOptionPane, like in class), table selection and CSV export. */
public final class Ui {

    private static final Logger LOGGER = Logger.getLogger(Ui.class.getName());
    private static final String TITLE = "USIU-Africa Cafeteria";

    /** Something that talks to the database and may fail. */
    public interface DbTask {
        void run() throws Exception;
    }

    private Ui() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, TITLE, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, TITLE, JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, TITLE, JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, TITLE, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Runs a database task and turns any failure into a friendly message instead of a crash. */
    public static void safe(Component parent, DbTask task) {
        try {
            task.run();
        } catch (OrderException ex) {
            warn(parent, ex.getMessage());
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Database error", ex);
            error(parent, dbMessage(ex));
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error", ex);
            error(parent, "Something went wrong: " + ex.getMessage());
        }
    }

    /** Same as safe() but silent: used by timers that refresh a list every few seconds. */
    public static void quiet(DbTask task) {
        try {
            task.run();
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Background refresh failed", ex);
        }
    }

    public static String dbMessage(SQLException ex) {
        return "The database reported a problem:\n" + ex.getMessage()
                + "\n\nPlease check that MySQL is running in the XAMPP Control Panel.";
    }

    /** Calls the task every time the text in a field changes (used for live search boxes). */
    public static void onTextChange(javax.swing.text.JTextComponent field, Runnable task) {
        field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                task.run();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                task.run();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                task.run();
            }
        });
    }

    // ------------------------------------------------------------------ table helpers

    /** Hides the first column (the database id) from the user but keeps it in the model. */
    public static void hideFirstColumn(JTable table) {
        TableColumn c = table.getColumnModel().getColumn(0);
        table.removeColumn(c);
    }

    /** The id stored in the first column of the selected row, or -1 when nothing is selected. */
    public static int selectedId(JTable table) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return -1;
        }
        Object v = table.getModel().getValueAt(table.convertRowIndexToModel(viewRow), 0);
        return Integer.parseInt(String.valueOf(v));
    }

    /** Selects the row with this id again after a refresh. */
    public static void selectById(JTable table, int id) {
        if (id < 0) {
            return;
        }
        for (int r = 0; r < table.getRowCount(); r++) {
            Object v = table.getModel().getValueAt(table.convertRowIndexToModel(r), 0);
            if (String.valueOf(v).equals(String.valueOf(id))) {
                table.setRowSelectionInterval(r, r);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ export

    /** Saves what the table currently shows (after filtering and sorting) as a CSV file for Excel. */
    public static void exportCsv(Component parent, JTable table, String suggestedName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save as CSV");
        chooser.setSelectedFile(new File(suggestedName));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        List<String[]> rows = new ArrayList<>();
        String[] header = new String[table.getColumnCount()];
        for (int c = 0; c < header.length; c++) {
            header[c] = table.getColumnName(c);
        }
        rows.add(header);
        for (int r = 0; r < table.getRowCount(); r++) {
            String[] row = new String[header.length];
            for (int c = 0; c < header.length; c++) {
                Object v = table.getValueAt(r, c);
                row[c] = (v instanceof LocalDateTime)
                        ? ((LocalDateTime) v).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        : String.valueOf(v);
            }
            rows.add(row);
        }
        try {
            CsvExporter.write(file, rows);
            info(parent, "Saved " + (rows.size() - 1) + " rows to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            error(parent, "The file could not be saved: " + ex.getMessage());
        }
    }
}
