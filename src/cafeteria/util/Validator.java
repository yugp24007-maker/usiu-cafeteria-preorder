package cafeteria.util;

import java.util.regex.Pattern;

/** Input validation used by every form, so bad data never reaches the database. */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^(?:\\+?254|0)([17]\\d{8})$");

    private Validator() {
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static boolean isEmail(String s) {
        return s != null && EMAIL.matcher(s.trim()).matches();
    }

    public static boolean isKenyanPhone(String s) {
        return s != null && PHONE.matcher(s.replace(" ", "")).matches();
    }

    /** 0712 345 678, +254712345678 and 254712345678 all become 254712345678. */
    public static String normalizePhone(String s) {
        java.util.regex.Matcher m = PHONE.matcher(s.replace(" ", ""));
        return m.matches() ? "254" + m.group(1) : null;
    }

    /** Returns a message describing what is wrong with the password, or null when it is fine. */
    public static String passwordProblem(String pw) {
        if (pw == null || pw.length() < 8) {
            return "Password must be at least 8 characters long.";
        }
        boolean letter = false;
        boolean digit = false;
        for (char c : pw.toCharArray()) {
            if (Character.isLetter(c)) {
                letter = true;
            }
            if (Character.isDigit(c)) {
                digit = true;
            }
        }
        return (letter && digit) ? null : "Password must contain both letters and numbers.";
    }

    /** Parses a positive amount such as 150 or 149.50; returns -1 when it is not valid. */
    public static double parsePrice(String s) {
        try {
            double v = Double.parseDouble(s.trim());
            return (v > 0 && v < 100000) ? v : -1;
        } catch (RuntimeException ex) {
            return -1;
        }
    }
}
