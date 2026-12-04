package cafeteria.model;

public enum PaymentStatus {
    PENDING("Pending"),        // cash order waiting for the cashier
    PAID("Paid"),
    REFUND_DUE("Refund due"),  // order cancelled after it was paid
    REFUNDED("Refunded");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static PaymentStatus fromDb(String value) {
        return PaymentStatus.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
