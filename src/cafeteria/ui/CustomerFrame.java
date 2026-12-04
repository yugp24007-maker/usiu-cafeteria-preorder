package cafeteria.ui;

import cafeteria.model.Cart;
import cafeteria.model.Customer;
import cafeteria.model.Order;
import java.util.List;

/** The customer's window: menu, cart, orders and account. */
public class CustomerFrame extends DashboardFrame {

    private static final int TAB_CART = 1;
    private static final int TAB_ORDERS = 2;

    public CustomerFrame(Customer customer) {
        super(customer, "Customer");
        Cart cart = new Cart();
        // OrdersPanel is created before CartPanel because the cart's "after order" action needs it
        OrdersPanel orders = new OrdersPanel(customer, cart, () -> selectTab(TAB_CART));
        MenuPanel menu = new MenuPanel(cart);
        CartPanel cartPanel = new CartPanel(customer, cart, () -> selectTab(TAB_ORDERS));
        ProfilePanel profile = new ProfilePanel(customer, this::logout);

        addTab("Menu", menu);
        addTab("My cart", cartPanel);
        addTab("My orders", orders);
        addTab("My account", profile);

        cart.addChangeListener(() -> {
            int n = cart.getItemCount();
            setTabTitle(TAB_CART, n == 0 ? "My cart" : "My cart (" + n + ")");
        });

        // Observer idea from the presentation: the customer is told when the order is ready.
        every(6000, () -> {
            List<Order> ready = orders.pollForUpdates();
            for (Order o : ready) {
                Ui.info(this, "Good news! Order #" + o.getOrderId() + " is READY.\nPlease collect it at the counter.");
            }
        });
        loadSelected();
    }
}
