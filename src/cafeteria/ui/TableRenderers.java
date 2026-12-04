package cafeteria.ui;

import cafeteria.util.Money;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

/** How table cells are drawn: zebra rows, money, dates and coloured status words. */
public final class TableRenderers {

    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private TableRenderers() {
    }

    /** Normal cells: alternating row colours, padding, and readable dates. */
    public static class Zebra extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setFont(Theme.font(Font.PLAIN, 14f));
            if (!isSelected) {
                setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xFAF6EC));
                setForeground(Theme.INK);
            }
            return this;
        }

        @Override
        protected void setValue(Object value) {
            if (value instanceof LocalDateTime) {
                setText(((LocalDateTime) value).format(DATE_TIME));
            } else if (value instanceof LocalDate) {
                setText(((LocalDate) value).format(DATE));
            } else {
                super.setValue(value);
            }
        }
    }

    /** Right-aligned money such as KSh 1,250.00 for columns that hold a Double. */
    public static class MoneyCell extends Zebra {
        public MoneyCell() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof Number ? Money.fmt(((Number) value).doubleValue()) : String.valueOf(value));
        }
    }

    /** Right-aligned plain numbers (quantities, order numbers). */
    public static class NumberCell extends Zebra {
        public NumberCell() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }
    }

    /** Status words coloured by meaning: green for Ready, red for Cancelled, and so on. */
    public static class Status extends Zebra {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(Theme.font(Font.BOLD, 13f));
            setForeground(Theme.statusColor(String.valueOf(value)));
            return this;
        }
    }

    /** The navy header row. */
    public static class Header extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
            l.setOpaque(true);
            l.setBackground(Theme.NAVY);
            l.setForeground(Theme.CREAM);
            l.setFont(Theme.font(Font.BOLD, 13f));
            l.setBorder(new EmptyBorder(0, 10, 0, 10));
            l.setHorizontalAlignment(SwingConstants.LEFT);
            return l;
        }
    }
}
