package cafeteria.util;

import cafeteria.model.OrderStatus;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * Observer pattern: screens register here and are told whenever an order changes,
 * so the kitchen and cashier lists refresh without anyone pressing a button.
 */
public final class OrderEventBus {

    public interface OrderListener {
        void orderChanged(int orderId, OrderStatus status);
    }

    private static final OrderEventBus INSTANCE = new OrderEventBus();
    private final List<OrderListener> listeners = new ArrayList<>();

    private OrderEventBus() {
    }

    public static OrderEventBus getInstance() {
        return INSTANCE;
    }

    public synchronized void addListener(OrderListener l) {
        listeners.add(l);
    }

    public synchronized void removeListener(OrderListener l) {
        listeners.remove(l);
    }

    public void fire(int orderId, OrderStatus status) {
        List<OrderListener> copy;
        synchronized (this) {
            copy = new ArrayList<>(listeners);
        }
        for (OrderListener l : copy) {
            SwingUtilities.invokeLater(() -> l.orderChanged(orderId, status));
        }
    }
}
