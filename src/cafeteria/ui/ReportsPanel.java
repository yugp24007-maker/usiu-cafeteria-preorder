package cafeteria.ui;

import cafeteria.model.Admin;
import cafeteria.model.SalesReport;
import cafeteria.util.Money;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Sales report for a date range: totals, a bar chart, daily figures and best sellers. */
public class ReportsPanel extends JPanel implements Refreshable {

    private final Admin admin;
    private final JSpinner from = new JSpinner(new SpinnerDateModel());
    private final JSpinner to = new JSpinner(new SpinnerDateModel());
    private final JLabel totalSales = new JLabel("-");
    private final JLabel orders = new JLabel("-");
    private final JLabel average = new JLabel("-");
    private final JLabel cancelled = new JLabel("-");
    private final JLabel mpesa = new JLabel("-");
    private final JLabel cash = new JLabel("-");
    private final BarChartPanel chart = new BarChartPanel();
    private final DefaultTableModel topModel = Theme.readOnlyModel("Item", "Sold", "Revenue");
    private final JTable topTable = new JTable(topModel);
    private final DefaultTableModel dayModel = Theme.readOnlyModel("Date", "Sales");
    private final JTable dayTable = new JTable(dayModel);

    public ReportsPanel(Admin admin) {
        this.admin = admin;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // ---- top: heading, date range, stat cards
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Sales reports");
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Theme.muted("Cancelled orders are not counted as sales.");
        sub.setAlignmentX(LEFT_ALIGNMENT);
        from.setEditor(new JSpinner.DateEditor(from, "dd MMM yyyy"));
        to.setEditor(new JSpinner.DateEditor(to, "dd MMM yyyy"));
        from.setValue(toDate(LocalDate.now().minusDays(6)));
        to.setValue(toDate(LocalDate.now()));
        from.setPreferredSize(new Dimension(130, 36));
        to.setPreferredSize(new Dimension(130, 36));
        JPanel range = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        range.setOpaque(false);
        range.setAlignmentX(LEFT_ALIGNMENT);
        range.setBorder(new EmptyBorder(10, 0, 10, 0));
        RoundedButton run = Theme.primaryButton("Show report");
        RoundedButton today = Theme.ghostButton("Today");
        RoundedButton week = Theme.ghostButton("Last 7 days");
        RoundedButton month = Theme.ghostButton("Last 30 days");
        run.addActionListener(e -> load());
        today.addActionListener(e -> preset(0));
        week.addActionListener(e -> preset(6));
        month.addActionListener(e -> preset(29));
        range.add(Theme.fieldLabel("FROM"));
        range.add(from);
        range.add(Theme.fieldLabel("TO"));
        range.add(to);
        range.add(run);
        range.add(today);
        range.add(week);
        range.add(month);
        JPanel cards = new JPanel(new GridLayout(1, 6, 10, 0));
        cards.setOpaque(false);
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        cards.add(card("TOTAL SALES", totalSales));
        cards.add(card("ORDERS", orders));
        cards.add(card("AVERAGE ORDER", average));
        cards.add(card("M-PESA", mpesa));
        cards.add(card("CASH", cash));
        cards.add(card("CANCELLED", cancelled));
        north.add(title);
        north.add(sub);
        north.add(range);
        north.add(cards);
        add(north, BorderLayout.NORTH);

        // ---- middle: chart
        RoundedPanel chartCard = new RoundedPanel(new BorderLayout(0, 6));
        chartCard.setBorder(new EmptyBorder(12, 16, 10, 16));
        chartCard.add(Theme.heading("Sales per day"), BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);
        chartCard.setPreferredSize(new Dimension(100, 260));
        add(chartCard, BorderLayout.CENTER);

        // ---- bottom: tables
        Theme.styleTable(topTable);
        Theme.styleTable(dayTable);
        topTable.setAutoCreateRowSorter(true);
        topTable.getColumn("Sold").setCellRenderer(new TableRenderers.NumberCell());
        topTable.getColumn("Revenue").setCellRenderer(new TableRenderers.MoneyCell());
        dayTable.getColumn("Sales").setCellRenderer(new TableRenderers.MoneyCell());
        JPanel bottom = new JPanel(new GridLayout(1, 2, 14, 0));
        bottom.setOpaque(false);
        bottom.setPreferredSize(new Dimension(100, 210));
        bottom.add(tablePanel("Best sellers", topTable, "top_items.csv"));
        bottom.add(tablePanel("Daily sales", dayTable, "daily_sales.csv"));
        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel tablePanel(String heading, JTable t, String csvName) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.heading(heading), BorderLayout.WEST);
        RoundedButton export = Theme.ghostButton("Export CSV");
        export.addActionListener(e -> Ui.exportCsv(this, t, csvName));
        head.add(export, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);
        p.add(Theme.scroll(t), BorderLayout.CENTER);
        return p;
    }

    private RoundedPanel card(String caption, JLabel value) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(0, 2));
        p.setBorder(new EmptyBorder(10, 14, 10, 14));
        value.setFont(Theme.font(Font.BOLD, 18f));
        value.setForeground(Theme.NAVY);
        p.add(Theme.fieldLabel(caption), BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate toLocal(Object v) {
        return ((Date) v).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void preset(int daysBack) {
        from.setValue(toDate(LocalDate.now().minusDays(daysBack)));
        to.setValue(toDate(LocalDate.now()));
        load();
    }

    @Override
    public void load() {
        LocalDate f = toLocal(from.getValue());
        LocalDate t = toLocal(to.getValue());
        if (t.isBefore(f)) {
            Ui.warn(this, "The end date must not be before the start date.");
            return;
        }
        if (f.plusDays(366).isBefore(t)) {
            Ui.warn(this, "Please choose a range of at most one year.");
            return;
        }
        Ui.safe(this, () -> show(admin.generateReport(f, t)));
    }

    private void show(SalesReport r) {
        totalSales.setText(Money.fmt(r.totalSales));
        orders.setText(String.valueOf(r.orderCount));
        average.setText(Money.fmt(r.averageOrder()));
        mpesa.setText(Money.fmt(r.mpesaSales));
        cash.setText(Money.fmt(r.cashSales));
        cancelled.setText(String.valueOf(r.cancelledCount));
        chart.setData(r.dailySales);
        topModel.setRowCount(0);
        for (SalesReport.TopItem i : r.topItems) {
            topModel.addRow(new Object[]{i.name, i.quantity, i.revenue});
        }
        dayModel.setRowCount(0);
        r.dailySales.forEach((d, v) -> dayModel.addRow(new Object[]{d.toString(), v}));
    }
}
