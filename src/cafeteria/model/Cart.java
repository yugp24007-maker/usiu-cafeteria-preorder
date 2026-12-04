package cafeteria.model;

import cafeteria.util.Money;
import java.util.ArrayList;
import java.util.List;

/** The customer's shopping basket before an order is placed. */
public class Cart {

    public static final int MAX_PER_ITEM = 20;

    private final List<OrderItem> items = new ArrayList<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private int editingOrderId = 0; // > 0 while the customer is changing an existing, unpaid order

    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    private void changed() {
        for (Runnable l : listeners) {
            l.run();
        }
    }

    /** Returns false if the quantity would go over the limit. */
    public boolean add(MenuItem item, int quantity) {
        for (OrderItem line : items) {
            if (line.getItemId() == item.getItemId()) {
                if (line.getQuantity() + quantity > MAX_PER_ITEM) {
                    return false;
                }
                line.setQuantity(line.getQuantity() + quantity);
                changed();
                return true;
            }
        }
        if (quantity > MAX_PER_ITEM) {
            return false;
        }
        items.add(new OrderItem(item.getItemId(), item.getName(), quantity, item.getEffectivePrice()));
        changed();
        return true;
    }

    /** Changes a quantity by +1 or -1; a quantity of 0 removes the line. */
    public void changeQuantity(int itemId, int delta) {
        for (OrderItem line : items) {
            if (line.getItemId() == itemId) {
                int q = line.getQuantity() + delta;
                if (q <= 0) {
                    items.remove(line);
                } else if (q <= MAX_PER_ITEM) {
                    line.setQuantity(q);
                }
                changed();
                return;
            }
        }
    }

    public void remove(int itemId) {
        items.removeIf(line -> line.getItemId() == itemId);
        changed();
    }

    public void clear() {
        items.clear();
        editingOrderId = 0;
        changed();
    }

    /** Copies an existing order's lines into the cart so the customer can change them. */
    public void loadFromOrder(Order order) {
        items.clear();
        for (OrderItem line : order.getItems()) {
            items.add(new OrderItem(line.getItemId(), line.getItemName(), line.getQuantity(), line.getUnitPrice()));
        }
        editingOrderId = order.getOrderId();
        changed();
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Total number of portions in the cart (2 x Pilau + 1 x Soda = 3). */
    public int getItemCount() {
        int n = 0;
        for (OrderItem line : items) {
            n += line.getQuantity();
        }
        return n;
    }

    public double getTotal() {
        double sum = 0;
        for (OrderItem line : items) {
            sum += line.getSubtotal();
        }
        return Money.round2(sum);
    }

    public int getEditingOrderId() {
        return editingOrderId;
    }
}
