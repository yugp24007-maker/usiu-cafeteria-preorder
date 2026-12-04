package cafeteria.model;

public enum PaymentMethod {
    MPESA("M-Pesa"),
    CASH("Cash");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static PaymentMethod fromDb(String value) {
        return PaymentMethod.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
