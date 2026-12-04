package cafeteria.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * The look of the whole program in one place: the navy, amber and cream colours from our
 * presentation, the fonts, and small "factory" methods that build styled buttons, fields and tables.
 */
public final class Theme {

    public static final Color NAVY = new Color(0x14213D);
    public static final Color NAVY_SOFT = new Color(0x24365F);
    public static final Color AMBER = new Color(0xF2A541);
    public static final Color AMBER_DARK = new Color(0xD98A1F);
    public static final Color CREAM = new Color(0xFBF8F1);
    public static final Color CARD = new Color(0xFFFDF8);
    public static final Color INK = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x5B6477);
    public static final Color LINE = new Color(0xE3D9C3);
    public static final Color GREEN = new Color(0x1F7A4D);
    public static final Color RED = new Color(0xB42318);
    public static final Color BLUE = new Color(0x1D5FA8);

    private static String family;

    private Theme() {
    }

    private static String family() {
        if (family == null) {
            Set<String> installed = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            family = "SansSerif";
            for (String candidate : new String[]{"Segoe UI", "Inter", "Helvetica Neue", "Arial"}) {
                if (installed.contains(candidate)) {
                    family = candidate;
                    break;
                }
            }
        }
        return family;
    }

    public static Font font(int style, float size) {
        return new Font(family(), style, 12).deriveFont(style, size);
    }

    /** Sets the Nimbus look and feel (as in class) with our colours. Call once, before any window opens. */
    public static void install() {
        try {
            UIManager.put("control", CREAM);
            UIManager.put("nimbusBase", NAVY);
            UIManager.put("nimbusBlueGrey", new Color(0xC9CFDB));
            UIManager.put("nimbusFocus", AMBER);
            UIManager.put("nimbusSelectionBackground", AMBER);
            UIManager.put("nimbusSelectedText", NAVY);
            UIManager.put("text", INK);
            UIManager.put("defaultFont", font(Font.PLAIN, 14f));
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            // if Nimbus is missing the default look is fine
        }
        UIManager.put("OptionPane.messageFont", font(Font.PLAIN, 14f));
        UIManager.put("OptionPane.buttonFont", font(Font.BOLD, 13f));
    }

    // ------------------------------------------------------------------ small building blocks

    public static JPanel page() {
        JPanel p = new JPanel();
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(18, 22, 18, 22));
        return p;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 26f));
        l.setForeground(NAVY);
        return l;
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 18f));
        l.setForeground(NAVY);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.PLAIN, 13f));
        l.setForeground(MUTED);
        return l;
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 12f));
        l.setForeground(MUTED);
        return l;
    }

    public static void styleField(JComponent c) {
        c.setFont(font(Font.PLAIN, 14f));
        c.setForeground(INK);
        c.setBackground(Color.WHITE);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1), new EmptyBorder(7, 10, 7, 10)));
        c.setPreferredSize(new Dimension(c.getPreferredSize().width, 38));
    }

    public static JTextField field(int columns) {
        JTextField f = new JTextField(columns);
        styleField(f);
        return f;
    }

    public static JPasswordField passwordField(int columns) {
        JPasswordField f = new JPasswordField(columns);
        styleField(f);
        return f;
    }

    /** Amber button for the main action on a screen. */
    public static RoundedButton primaryButton(String text) {
        return new RoundedButton(text, AMBER, NAVY);
    }

    public static RoundedButton darkButton(String text) {
        return new RoundedButton(text, NAVY, CREAM);
    }

    public static RoundedButton dangerButton(String text) {
        return new RoundedButton(text, RED, Color.WHITE);
    }

    public static RoundedButton ghostButton(String text) {
        return new RoundedButton(text, new Color(0xEFE7D3), NAVY);
    }

    // ------------------------------------------------------------------ tables

    /** A read-only table model; sorting works on numbers and dates because the column class follows the data. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                for (int r = 0; r < getRowCount(); r++) {
                    Object v = getValueAt(r, column);
                    if (v != null) {
                        return v.getClass();
                    }
                }
                return Object.class;
            }
        };
    }

    /** Gives a JTable our look. Call after the model is set. */
    public static void styleTable(JTable t) {
        t.setRowHeight(34);
        t.setFont(font(Font.PLAIN, 14f));
        t.setForeground(INK);
        t.setBackground(Color.WHITE);
        t.setGridColor(new Color(0xEEE7D6));
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(new Color(0xFCE3B4));
        t.setSelectionForeground(NAVY);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
        t.setDefaultRenderer(Object.class, new TableRenderers.Zebra());
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new TableRenderers.Header());
        h.setPreferredSize(new Dimension(0, 38));
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(LINE, 1));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    /** Colour used for words such as Ready, Cancelled or Pending. */
    public static Color statusColor(String text) {
        switch (text == null ? "" : text) {
            case "Ready":
            case "Active today":
            case "Active":
            case "Paid":
                return GREEN;
            case "Cancelled":
            case "Refund due":
            case "Deactivated":
                return RED;
            case "Preparing":
            case "Pending":
            case "Placed":
                return AMBER_DARK;
            case "Upcoming":
                return BLUE;
            default:
                return MUTED; // Collected, Expired, Refunded, ...
        }
    }
}
