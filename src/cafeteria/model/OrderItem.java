package cafeteria.model;

import cafeteria.util.Money;

/** One line of an order. It belongs to exactly one Order (composition) and refers to a MenuItem. */
public class OrderItem {

    private int itemId;
    private String itemName;
    private int quantity;
    private double unitPrice; // price at the time of ordering, so later price changes do not alter old orders

    public OrderItem() {
    }

    public OrderItem(int itemId, String itemName, int quantity, double unitPrice) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public double getSubtotal() {
        return Money.round2(quantity * unitPrice);
    }
}
