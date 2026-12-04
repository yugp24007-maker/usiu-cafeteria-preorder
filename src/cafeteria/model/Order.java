package cafeteria.model;

import cafeteria.util.Money;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A customer's order. It contains one or more OrderItems and is paid by one Payment. */
public class Order {

    private int orderId;
    private int customerId;
    private String customerName;
    private OrderStatus status = OrderStatus.PLACED;
    private LocalDateTime createdAt = LocalDateTime.now();
    private double total;
    private String summary = "";            // e.g. "2 x Pilau, 1 x Soda" (filled by list queries)
    private final List<OrderItem> items = new ArrayList<>();
    private Payment payment;

    /** Adds a menu item; adding the same item again increases its quantity. */
    public void addItem(MenuItem item, int quantity) {
        for (OrderItem line : items) {
            if (line.getItemId() == item.getItemId()) {
                line.setQuantity(line.getQuantity() + quantity);
                calculateTotal();
                return;
            }
        }
        items.add(new OrderItem(item.getItemId(), item.getName(), quantity, item.getEffectivePrice()));
        calculateTotal();
    }

    public void removeItem(int itemId) {
        items.removeIf(line -> line.getItemId() == itemId);
        calculateTotal();
    }

    /** Adds up the lines and stores the answer in the total. */
    public double calculateTotal() {
        double sum = 0;
        for (OrderItem line : items) {
            sum += line.getSubtotal();
        }
        total = Money.round2(sum);
        return total;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary == null ? "" : summary;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }
}
