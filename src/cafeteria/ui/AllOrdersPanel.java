package cafeteria.ui;

import cafeteria.dao.OrderDAO;
import cafeteria.model.Order;
import cafeteria.model.OrderStatus;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** READ: every order in the system, with search, status filter, printing and CSV export. */
public class AllOrdersPanel extends JPanel implements Refreshable {

    private static final String ALL = "All statuses";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DefaultTableModel model = Theme.readOnlyModel("id", "Order", "Placed", "Customer", "Items", "Total",
            "Payment", "Status");
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = Theme.field(18);
    private final JComboBox<String> status = new JComboBox<>();
    private final JLabel count = Theme.muted(" ");

    public AllOrdersPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("All orders");
        title.setAlignmentX(LEFT_ALIGNMENT);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        filters.setAlignmentX(LEFT_ALIGNMENT);
        filters.setBorder(new EmptyBorder(10, 0, 0, 0));
        status.addItem(ALL);
        for (OrderStatus s : OrderStatus.values()) {
            status.addItem(s.label());
        }
        status.setPreferredSize(new java.awt.Dimension(170, 38));
        RoundedButton export = Theme.primaryButton("Export CSV");
        RoundedButton print = Theme.ghostButton("Print");
        RoundedButton refresh = Theme.ghostButton("Refresh");
        export.addActionListener(e -> Ui.exportCsv(this, table, "orders.csv"));
        print.addActionListener(e -> {
            try {
                table.print();
            } catch (java.awt.print.PrinterException ex) {
                Ui.error(this, "Printing failed: " + ex.getMessage());
            }
        });
        refresh.addActionListener(e -> load());
        filters.add(Theme.fieldLabel("SEARCH"));
        filters.add(search);
        filters.add(status);
        filters.add(export);
        filters.add(print);
        filters.add(refresh);
        filters.add(count);
        north.add(title);
        north.add(filters);
        add(north, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setRowSorter(sorter);
        Ui.hideFirstColumn(table);
        table.getColumn("Total").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Status").setCellRenderer(new TableRenderers.Status());
        table.getColumn("Order").setPreferredWidth(70);
        table.getColumn("Items").setPreferredWidth(300);
        add(Theme.scroll(table), BorderLayout.CENTER);

        Ui.onTextChange(search, this::applyFilter);
        status.addActionListener(e -> applyFilter());
    }

    @Override
    public void load() {
        Ui.safe(this, () -> {
            List<Order> list = new OrderDAO().findAll();
            model.setRowCount(0);
            for (Order o : list) {
                String pay = o.getPayment() == null ? "-"
                        : o.getPayment().getMethod().label() + " (" + o.getPayment().getStatus() + ")";
                model.addRow(new Object[]{o.getOrderId(), "#" + o.getOrderId(),
                    o.getCreatedAt() == null ? "" : o.getCreatedAt().format(WHEN), o.getCustomerName(),
                    o.getSummary(), o.getTotal(), pay, o.getStatus().label()});
            }
            applyFilter();
        });
    }

    private void applyFilter() {
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String q = search.getText().trim();
        if (!q.isEmpty()) {
            filters.add(RowFilter.<DefaultTableModel, Integer>regexFilter("(?i)" + Pattern.quote(q), 1, 3, 4, 6));
        }
        String s = (String) status.getSelectedItem();
        if (s != null && !ALL.equals(s)) {
            filters.add(RowFilter.<DefaultTableModel, Integer>regexFilter("^" + Pattern.quote(s) + "$", 7));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        count.setText(table.getRowCount() + " of " + model.getRowCount() + " orders");
    }
}
