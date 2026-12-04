package cafeteria.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The numbers shown on the admin's Reports tab. */
public class SalesReport {

    /** One row of the "best sellers" table. */
    public static class TopItem {
        public final String name;
        public final int quantity;
        public final double revenue;

        public TopItem(String name, int quantity, double revenue) {
            this.name = name;
            this.quantity = quantity;
            this.revenue = revenue;
        }
    }

    public LocalDate from;
    public LocalDate to;
    public int orderCount;
    public int cancelledCount;
    public double totalSales;
    public double mpesaSales;
    public double cashSales;
    public final Map<LocalDate, Double> dailySales = new LinkedHashMap<>(); // every day in the range, 0 when empty
    public final List<TopItem> topItems = new ArrayList<>();

    public double averageOrder() {
        return orderCount == 0 ? 0 : totalSales / orderCount;
    }
}
