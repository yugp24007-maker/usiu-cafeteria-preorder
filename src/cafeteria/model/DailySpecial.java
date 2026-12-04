package cafeteria.model;

import java.time.LocalDate;

/** A discount on one menu item for one day. It "applies to" a MenuItem. */
public class DailySpecial {

    private int specialId;
    private int itemId;
    private String itemName;
    private double discountPercent;
    private LocalDate validOn;

    public int getSpecialId() {
        return specialId;
    }

    public void setSpecialId(int specialId) {
        this.specialId = specialId;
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

    public double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(double discountPercent) {
        this.discountPercent = discountPercent;
    }

    public LocalDate getValidOn() {
        return validOn;
    }

    public void setValidOn(LocalDate validOn) {
        this.validOn = validOn;
    }

    public String statusText() {
        LocalDate today = LocalDate.now();
        if (validOn.equals(today)) {
            return "Active today";
        }
        return validOn.isAfter(today) ? "Upcoming" : "Expired";
    }
}
