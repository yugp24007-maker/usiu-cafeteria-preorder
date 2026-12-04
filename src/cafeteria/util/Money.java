package cafeteria.util;

import java.util.Locale;

public final class Money {

    private Money() {
    }

    public static String fmt(double amount) {
        return String.format(Locale.US, "KSh %,.2f", amount);
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
