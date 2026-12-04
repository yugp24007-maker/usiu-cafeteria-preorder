package cafeteria.model;

import cafeteria.util.Money;

public class MenuItem {

    private int itemId;
    private String name;
    private String description;
    private double price;
    private boolean available = true;
    private int categoryId;          // 0 means "no category"
    private String categoryName;
    private double discountPercent;  // today's daily special, 0 when there is none

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(double discountPercent) {
        this.discountPercent = discountPercent;
    }

    public boolean hasSpecial() {
        return discountPercent > 0;
    }

    /** The price the customer really pays today, after any daily special. */
    public double getEffectivePrice() {
        return Money.round2(price * (1 - discountPercent / 100.0));
    }

    @Override
    public String toString() {
        return name;
    }
}
