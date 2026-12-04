package cafeteria.util;

import cafeteria.model.Order;
import cafeteria.model.OrderItem;
import cafeteria.model.Payment;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Builds the plain-text receipt shown (and printed) for an order. */
public final class Receipt {

    private Receipt() {
    }

    public static String text(Order o) {
        StringBuilder sb = new StringBuilder();
        String bar = "------------------------------------------\n";
        sb.append("        USIU-AFRICA CAFETERIA\n");
        sb.append("             ORDER RECEIPT\n");
        sb.append(bar);
        sb.append(String.format("Order no.  : #%d%n", o.getOrderId()));
        sb.append("Date       : ").append(o.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))).append('\n');
        sb.append("Customer   : ").append(o.getCustomerName()).append('\n');
        sb.append("Status     : ").append(o.getStatus().label()).append('\n');
        sb.append(bar);
        for (OrderItem line : o.getItems()) {
            sb.append(String.format(Locale.US, "%-24s %2d x %7.2f%n", cut(line.getItemName(), 24),
                    line.getQuantity(), line.getUnitPrice()));
            sb.append(String.format(Locale.US, "%42s%n", String.format(Locale.US, "%,.2f", line.getSubtotal())));
        }
        sb.append(bar);
        sb.append(String.format(Locale.US, "TOTAL%37s%n", Money.fmt(o.getTotal())));
        Payment p = o.getPayment();
        if (p != null) {
            sb.append(bar);
            sb.append("Paid with  : ").append(p.getMethod().label()).append(" (").append(p.getStatus().label()).append(")\n");
            if (p.getReference() != null) {
                sb.append("Reference  : ").append(p.getReference()).append('\n');
            }
        }
        sb.append(bar);
        sb.append("     Thank you for ordering ahead!\n");
        return sb.toString();
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + ".";
    }
}
