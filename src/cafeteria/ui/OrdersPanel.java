package cafeteria.ui;

import cafeteria.model.Cart;
import cafeteria.model.Customer;
import cafeteria.model.Order;
import cafeteria.model.OrderStatus;
import cafeteria.util.Money;
import cafeteria.util.Receipt;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** READ / UPDATE / DELETE for the customer: order history, modify an unpaid order, cancel, receipt. */
public class OrdersPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Customer customer;
    private final Cart cart;
    private final Runnable goToCart;
    private final DefaultTableModel model = Theme.readOnlyModel("id", "Order", "Placed", "Items", "Total", "Payment", "Status");
    private final JTable table = new JTable(model);
    private final JLabel info = Theme.muted("Select an order to see what you can do with it.");
    private final RoundedButton modify = Theme.darkButton("Modify order");
    private final RoundedButton cancel = Theme.dangerButton("Cancel order");
    private final RoundedButton receipt = Theme.primaryButton("View receipt");
    private final Map<Integer, OrderStatus> lastStatus = new HashMap<>();
    private final List<Order> orders = new ArrayList<>();

    public OrdersPanel(Customer customer, Cart cart, Runnable goToCart) {
        this.customer = customer;
        this.cart = cart;
        this.goToCart = goToCart;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("My orders");
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Theme.muted("This list refreshes by itself. You can change or cancel an order until the kitchen starts.");
        sub.setAlignmentX(LEFT_ALIGNMENT);
        north.add(title);
        north.add(sub);
        add(north, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        Ui.hideFirstColumn(table);
        table.getColumn("Total").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Status").setCellRenderer(new TableRenderers.Status());
        table.getColumn("Order").setPreferredWidth(70);
        table.getColumn("Placed").setPreferredWidth(140);
        table.getColumn("Items").setPreferredWidth(330);
        table.getColumn("Payment").setPreferredWidth(170);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                updateButtons(); // like in class: clicking a row loads it
                if (e.getClickCount() == 2) {
                    showReceipt();
                }
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        add(Theme.scroll(table), BorderLayout.CENTER);

        RoundedPanel bar = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setBorder(new EmptyBorder(12, 16, 12, 16));
        RoundedButton print = Theme.ghostButton("Print list");
        RoundedButton refresh = Theme.ghostButton("Refresh");
        modify.addActionListener(e -> modifySelected());
        cancel.addActionListener(e -> cancelSelected());
        receipt.addActionListener(e -> showReceipt());
        print.addActionListener(e -> {
            try {
                table.print();
            } catch (java.awt.print.PrinterException ex) {
                Ui.error(this, "Printing failed: " + ex.getMessage());
            }
        });
        refresh.addActionListener(e -> load());
        bar.add(receipt);
        bar.add(modify);
        bar.add(cancel);
        bar.add(print);
        bar.add(refresh);
        bar.add(info);
        add(bar, BorderLayout.SOUTH);
        updateButtons();
    }

    @Override
    public void load() {
        Ui.safe(this, () -> fill(customer.viewHistory()));
    }

    /** Called by a timer: refreshes silently and returns the orders that just became READY. */
    public List<Order> pollForUpdates() {
        List<Order> ready = new ArrayList<>();
        Ui.quiet(() -> {
            List<Order> list = customer.viewHistory();
            for (Order o : list) {
                OrderStatus before = lastStatus.get(o.getOrderId());
                if (before != null && before != OrderStatus.READY && o.getStatus() == OrderStatus.READY) {
                    ready.add(o);
                }
            }
            fill(list);
        });
        return ready;
    }

    private void fill(List<Order> list) {
        int keep = Ui.selectedId(table);
        orders.clear();
        orders.addAll(list);
        model.setRowCount(0);
        lastStatus.clear();
        for (Order o : list) {
            lastStatus.put(o.getOrderId(), o.getStatus());
            String pay = o.getPayment() == null ? "-"
                    : o.getPayment().getMethod().label() + " (" + o.getPayment().getStatus() + ")";
            model.addRow(new Object[]{o.getOrderId(), "#" + o.getOrderId(),
                o.getCreatedAt() == null ? "" : o.getCreatedAt().format(WHEN),
                o.getSummary(), o.getTotal(), pay, o.getStatus().label()});
        }
        Ui.selectById(table, keep);
        updateButtons();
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
        boolean has = o != null;
        receipt.setEnabled(has);
        modify.setEnabled(has && o.getStatus() == OrderStatus.PLACED);
        cancel.setEnabled(has && o.getStatus().isCancellable());
        if (!has) {
            info.setText("Select an order to see what you can do with it.");
        } else if (o.getStatus() == OrderStatus.READY) {
            info.setText("Order #" + o.getOrderId() + " is READY. Please collect it at the counter.");
        } else if (o.getStatus() == OrderStatus.PLACED) {
            info.setText("Waiting for payment at the cashier. You can still change it.");
        } else if (o.getStatus() == OrderStatus.PAID) {
            info.setText("Paid. You can cancel until the kitchen starts preparing.");
        } else {
            info.setText("Status: " + o.getStatus().label());
        }
    }

    private void modifySelected() {
        Order o = selected();
        if (o == null) {
            return;
        }
        if (!cart.isEmpty() && !Ui.confirm(this, "Your cart has items in it. Replace them with order #"
                + o.getOrderId() + "?")) {
            return;
        }
        Ui.safe(this, () -> {
            Order full = new cafeteria.dao.OrderDAO().findById(o.getOrderId());
            if (full == null || full.getStatus() != OrderStatus.PLACED) {
                Ui.warn(this, "This order can no longer be changed.");
                load();
                return;
            }
            cart.loadFromOrder(full);
            goToCart.run();
        });
    }

    private void cancelSelected() {
        Order o = selected();
        if (o == null) {
            return;
        }
        String extra = o.getStatus() == OrderStatus.PAID
                ? "\n\nYou already paid, so a refund will be due at the cashier." : "";
        if (!Ui.confirm(this, "Cancel order #" + o.getOrderId() + " (" + Money.fmt(o.getTotal()) + ")?" + extra)) {
            return;
        }
        Ui.safe(this, () -> {
            boolean refund = customer.cancelOrder(o.getOrderId());
            Ui.info(this, refund
                    ? "Order #" + o.getOrderId() + " was cancelled.\nPlease see the cashier for your refund."
                    : "Order #" + o.getOrderId() + " was cancelled.");
            load();
        });
    }

    private void showReceipt() {
        Order o = selected();
        if (o == null) {
            return;
        }
        Ui.safe(this, () -> {
            Order full = new cafeteria.dao.OrderDAO().findById(o.getOrderId());
            if (full == null) {
                return;
            }
            JTextArea area = new JTextArea(Receipt.text(full));
            area.setEditable(false);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            area.setBorder(new EmptyBorder(10, 12, 10, 12));
            JScrollPane sp = new JScrollPane(area);
            sp.setPreferredSize(new Dimension(420, 380));
            Object[] options = {"Print", "Close"};
            int choice = javax.swing.JOptionPane.showOptionDialog(this, sp, "Receipt - order #" + o.getOrderId(),
                    javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
            if (choice == 0) {
                try {
                    area.print();
                } catch (java.awt.print.PrinterException ex) {
                    Ui.error(this, "Printing failed: " + ex.getMessage());
                }
            }
        });
    }
}
