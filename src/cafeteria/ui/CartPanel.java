package cafeteria.ui;

import cafeteria.model.Cart;
import cafeteria.model.Customer;
import cafeteria.model.Order;
import cafeteria.model.OrderItem;
import cafeteria.model.Payment;
import cafeteria.model.PaymentFactory;
import cafeteria.model.PaymentMethod;
import cafeteria.util.Money;
import cafeteria.util.Validator;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * The cart and the checkout. Placing an order <<include>>s making the payment, exactly as in our use case diagram.
 * The same screen is used to change an unpaid order (the "Modify order" use case).
 */
public class CartPanel extends JPanel implements Refreshable {

    private final Customer customer;
    private final Cart cart;
    private final Runnable afterOrder;

    private final DefaultTableModel model = Theme.readOnlyModel("id", "Item", "Qty", "Unit price", "Subtotal");
    private final JTable table = new JTable(model);
    private final JLabel banner = new JLabel(" ");
    private final JLabel countLabel = Theme.muted("0 items");
    private final JLabel totalLabel = new JLabel(Money.fmt(0));
    private final JRadioButton mpesa = new JRadioButton("M-Pesa (pay now)", true);
    private final JRadioButton cash = new JRadioButton("Cash (pay at the cashier)");
    private final JTextField phone = Theme.field(16);
    private final RoundedButton placeButton = Theme.primaryButton("Place order");
    private final RoundedButton stopEditing = Theme.ghostButton("Stop editing");

    public CartPanel(Customer customer, Cart cart, Runnable afterOrder) {
        this.customer = customer;
        this.cart = cart;
        this.afterOrder = afterOrder;
        setLayout(new BorderLayout(18, 0));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // ---- left: heading, banner, table, buttons
        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setOpaque(false);
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Your cart");
        title.setAlignmentX(LEFT_ALIGNMENT);
        banner.setFont(Theme.font(Font.BOLD, 13f));
        banner.setForeground(Theme.AMBER_DARK);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        head.add(title);
        head.add(banner);
        left.add(head, BorderLayout.NORTH);

        Theme.styleTable(table);
        Ui.hideFirstColumn(table);
        table.getColumn("Qty").setCellRenderer(new TableRenderers.NumberCell());
        table.getColumn("Unit price").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Subtotal").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Item").setPreferredWidth(260);
        left.add(Theme.scroll(table), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        RoundedButton plus = Theme.darkButton("+ 1");
        RoundedButton minus = Theme.darkButton("- 1");
        RoundedButton remove = Theme.ghostButton("Remove item");
        RoundedButton clear = Theme.ghostButton("Empty cart");
        plus.addActionListener(e -> change(1));
        minus.addActionListener(e -> change(-1));
        remove.addActionListener(e -> {
            int id = Ui.selectedId(table);
            if (id > 0) {
                cart.remove(id);
            }
        });
        clear.addActionListener(e -> {
            if (!cart.isEmpty() && Ui.confirm(this, "Remove everything from your cart?")) {
                cart.clear();
            }
        });
        buttons.add(plus);
        buttons.add(minus);
        buttons.add(remove);
        buttons.add(clear);
        left.add(buttons, BorderLayout.SOUTH);
        add(left, BorderLayout.CENTER);

        // ---- right: summary and payment
        RoundedPanel card = new RoundedPanel(new BorderLayout());
        card.setPreferredSize(new Dimension(340, 100));
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel summary = Theme.heading("Order summary");
        summary.setAlignmentX(LEFT_ALIGNMENT);
        countLabel.setAlignmentX(LEFT_ALIGNMENT);
        JLabel totalCaption = Theme.fieldLabel("TOTAL");
        totalCaption.setAlignmentX(LEFT_ALIGNMENT);
        totalLabel.setFont(Theme.font(Font.BOLD, 30f));
        totalLabel.setForeground(Theme.NAVY);
        totalLabel.setAlignmentX(LEFT_ALIGNMENT);
        JLabel payCaption = Theme.fieldLabel("HOW WILL YOU PAY?");
        payCaption.setAlignmentX(LEFT_ALIGNMENT);
        ButtonGroup group = new ButtonGroup();
        for (JRadioButton r : new JRadioButton[]{mpesa, cash}) {
            group.add(r);
            r.setOpaque(false);
            r.setFont(Theme.font(Font.PLAIN, 14f));
            r.setAlignmentX(LEFT_ALIGNMENT);
            r.addActionListener(e -> refresh());
        }
        JLabel phoneCaption = Theme.fieldLabel("M-PESA PHONE NUMBER");
        phoneCaption.setAlignmentX(LEFT_ALIGNMENT);
        phone.setAlignmentX(LEFT_ALIGNMENT);
        phone.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        JLabel hint = new JLabel("<html><body style='width:230px'>M-Pesa: you approve a payment prompt and the kitchen "
                + "starts right away.<br><br>Cash: pay at the cashier. The kitchen starts after the cashier confirms.</body></html>");
        hint.setFont(Theme.font(Font.PLAIN, 12f));
        hint.setForeground(Theme.MUTED);
        hint.setAlignmentX(LEFT_ALIGNMENT);
        placeButton.setAlignmentX(LEFT_ALIGNMENT);
        placeButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        stopEditing.setAlignmentX(LEFT_ALIGNMENT);
        stopEditing.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        placeButton.addActionListener(e -> placeOrder());
        stopEditing.addActionListener(e -> cart.clear());

        inner.add(summary);
        inner.add(countLabel);
        inner.add(javax.swing.Box.createVerticalStrut(14));
        inner.add(totalCaption);
        inner.add(totalLabel);
        inner.add(javax.swing.Box.createVerticalStrut(18));
        inner.add(payCaption);
        inner.add(javax.swing.Box.createVerticalStrut(4));
        inner.add(mpesa);
        inner.add(cash);
        inner.add(javax.swing.Box.createVerticalStrut(10));
        inner.add(phoneCaption);
        inner.add(javax.swing.Box.createVerticalStrut(3));
        inner.add(phone);
        inner.add(javax.swing.Box.createVerticalStrut(12));
        inner.add(hint);
        inner.add(javax.swing.Box.createVerticalGlue());
        inner.add(placeButton);
        inner.add(javax.swing.Box.createVerticalStrut(8));
        inner.add(stopEditing);
        card.add(inner, BorderLayout.CENTER);
        add(card, BorderLayout.EAST);

        cart.addChangeListener(this::refresh);
        refresh();
    }

    @Override
    public void load() {
        refresh();
    }

    private void change(int delta) {
        int id = Ui.selectedId(table);
        if (id < 0) {
            Ui.info(this, "Please select an item in your cart first.");
            return;
        }
        cart.changeQuantity(id, delta);
    }

    /** Redraws the table, the total and the buttons from the cart. */
    private void refresh() {
        int keep = Ui.selectedId(table);
        model.setRowCount(0);
        for (OrderItem line : cart.getItems()) {
            model.addRow(new Object[]{line.getItemId(), line.getItemName(), line.getQuantity(),
                line.getUnitPrice(), line.getSubtotal()});
        }
        Ui.selectById(table, keep);
        int n = cart.getItemCount();
        countLabel.setText(n == 1 ? "1 item" : n + " items");
        totalLabel.setText(Money.fmt(cart.getTotal()));

        boolean editing = cart.getEditingOrderId() > 0;
        banner.setText(editing ? "Editing order #" + cart.getEditingOrderId()
                + ": change the items, then press Save changes." : " ");
        stopEditing.setVisible(editing);
        mpesa.setEnabled(!editing);
        cash.setEnabled(!editing);
        if (editing) {
            cash.setSelected(true);
        }
        phone.setEnabled(!editing && mpesa.isSelected());
        placeButton.setText(editing ? "Save changes" : "Place order");
    }

    private void placeOrder() {
        if (cart.isEmpty()) {
            Ui.info(this, "Your cart is empty. Add something from the menu first.");
            return;
        }
        if (cart.getEditingOrderId() > 0) {
            saveChanges();
            return;
        }
        PaymentMethod method = mpesa.isSelected() ? PaymentMethod.MPESA : PaymentMethod.CASH;
        if (method == PaymentMethod.MPESA && !Validator.isKenyanPhone(phone.getText())) {
            Ui.warn(this, "Please enter a valid Safaricom number, for example 0712 345 678.");
            return;
        }
        Order order = new Order();
        for (OrderItem line : cart.getItems()) {
            order.getItems().add(new OrderItem(line.getItemId(), line.getItemName(), line.getQuantity(), line.getUnitPrice()));
        }
        order.calculateTotal();
        Payment payment = PaymentFactory.create(method, order.getTotal(), phone.getText());

        if (!Ui.confirm(this, "Place this order for " + Money.fmt(order.getTotal()) + " and pay with "
                + method.label() + "?")) {
            return;
        }
        if (method == PaymentMethod.MPESA) {
            // SIMULATION of the M-Pesa prompt. A real system would call the Safaricom Daraja API here.
            int answer = JOptionPane.showConfirmDialog(this,
                    "SIMULATED M-PESA PAYMENT\n\n"
                    + "A request for " + Money.fmt(order.getTotal()) + " was sent to " + phone.getText().trim() + ".\n"
                    + "In a real system you would now enter your M-Pesa PIN on your phone.\n\n"
                    + "Approve this payment?",
                    "M-Pesa (simulation)", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                Ui.info(this, "Payment cancelled. Your order was not placed.");
                return;
            }
        }
        if (!payment.processPayment()) {
            Ui.warn(this, "The payment could not be completed. Please check the phone number.");
            return;
        }
        Ui.safe(this, () -> {
            int number = customer.placeOrder(order, payment);
            cart.clear();
            if (method == PaymentMethod.MPESA) {
                Ui.info(this, "Order #" + number + " is paid (reference " + payment.getReference()
                        + ").\nThe kitchen has received it. You will see when it is ready.");
            } else {
                Ui.info(this, "Order #" + number + " is placed.\nPlease pay " + Money.fmt(order.getTotal())
                        + " at the cashier so the kitchen can start.");
            }
            afterOrder.run();
        });
    }

    private void saveChanges() {
        int id = cart.getEditingOrderId();
        Ui.safe(this, () -> {
            customer.modifyOrder(id, cart.getItems());
            cart.clear();
            Ui.info(this, "Order #" + id + " was updated.");
            afterOrder.run();
        });
    }
}
