package cafeteria.ui;

import cafeteria.model.Order;
import cafeteria.util.OrderEventBus;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * One reusable screen for the staff roles: a live list of orders plus buttons that move the selected order
 * to its next step. The kitchen and the cashier tabs are all built from this class (polymorphism / reuse).
 * It listens to the OrderEventBus (Observer pattern) so it refreshes the moment any order changes.
 */
public class OrderActionPanel extends JPanel implements Refreshable, OrderEventBus.OrderListener {

    /** Loads the orders to show. */
    public interface Source {
        List<Order> get() throws Exception;
    }

    /** What a button does with the selected order. */
    public interface Step {
        void run(Order order) throws Exception;
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm");

    private final Source source;
    private final DefaultTableModel model = Theme.readOnlyModel("id", "Order", "Customer", "Items", "Total", "Time", "Status");
    private final JTable table = new JTable(model);
    private final List<Order> orders = new ArrayList<>();
    private final List<Action> actions = new ArrayList<>();
    private final JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final JLabel countLabel = Theme.muted(" ");

    private static final class Action {
        final RoundedButton button;
        final Predicate<Order> enabledFor;

        Action(RoundedButton button, Predicate<Order> enabledFor) {
            this.button = button;
            this.enabledFor = enabledFor;
        }
    }

    public OrderActionPanel(String title, String subtitle, Source source) {
        this.source = source;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel north = new JPanel();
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
        table.getColumn("Total").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Status").setCellRenderer(new TableRenderers.Status());
        table.getColumn("Order").setPreferredWidth(70);
        table.getColumn("Customer").setPreferredWidth(160);
        table.getColumn("Items").setPreferredWidth(360);
        table.getColumn("Time").setPreferredWidth(110);
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        add(Theme.scroll(table), BorderLayout.CENTER);

        RoundedPanel bar = new RoundedPanel(new BorderLayout());
        bar.setBorder(new EmptyBorder(12, 16, 12, 16));
        buttonBar.setOpaque(false);
        bar.add(buttonBar, BorderLayout.WEST);
        bar.add(countLabel, BorderLayout.EAST);
        add(bar, BorderLayout.SOUTH);
    }

    /** Adds a button. It is only enabled while the selected order passes enabledFor. */
    public OrderActionPanel addAction(String label, boolean primary, Predicate<Order> enabledFor,
            String confirmText, Step step) {
        RoundedButton b = primary ? Theme.primaryButton(label) : Theme.darkButton(label);
        b.addActionListener(e -> {
            Order o = selected();
            if (o == null) {
                return;
            }
            if (confirmText != null && !Ui.confirm(this, confirmText.replace("{order}", "#" + o.getOrderId()))) {
                return;
            }
            Ui.safe(this, () -> {
                step.run(o);
                load();
            });
            load(); // also refresh when the step was refused, so stale rows disappear
        });
        actions.add(new Action(b, enabledFor));
        buttonBar.add(b);
        return this;
    }

    public OrderActionPanel addRefreshButton() {
        RoundedButton r = Theme.ghostButton("Refresh");
        r.addActionListener(e -> load());
        buttonBar.add(r);
        return this;
    }

    private Order selected() {
        int id = Ui.selectedId(table);
        for (Order o : orders) {
            if (o.getOrderId() == id) {
                return o;
            }
        }
        return null;
    }

    private void updateButtons() {
        Order o = selected();
        for (Action a : actions) {
            a.button.setEnabled(o != null && a.enabledFor.test(o));
        }
    }

    @Override
    public void load() {
        Ui.safe(this, () -> fill(source.get()));
    }

    private void fill(List<Order> list) {
        int keep = Ui.selectedId(table);
        orders.clear();
        orders.addAll(list);
        model.setRowCount(0);
        for (Order o : list) {
            model.addRow(new Object[]{o.getOrderId(), "#" + o.getOrderId(), o.getCustomerName(), o.getSummary(),
                o.getTotal(), o.getCreatedAt() == null ? "" : o.getCreatedAt().format(TIME), o.getStatus().label()});
        }
        Ui.selectById(table, keep);
        countLabel.setText(list.size() == 1 ? "1 order" : list.size() + " orders");
        updateButtons();
    }

    // ---- Observer: refresh when anybody changes an order ----

    @Override
    public void orderChanged(int orderId, cafeteria.model.OrderStatus status) {
        if (isShowing()) {
            Ui.quiet(() -> fill(source.get()));
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        OrderEventBus.getInstance().addListener(this);
    }

    @Override
    public void removeNotify() {
        OrderEventBus.getInstance().removeListener(this);
        super.removeNotify();
    }
}
