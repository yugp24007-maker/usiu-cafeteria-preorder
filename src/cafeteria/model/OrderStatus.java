package cafeteria.model;

/**
 * The life of an order (see the activity diagram):
 * Placed -> Paid -> Preparing -> Ready -> Collected, or Cancelled before the kitchen starts.
 */
public enum OrderStatus {
    PLACED("Placed"),
    PAID("Paid"),
    PREPARING("Preparing"),
    READY("Ready"),
    COLLECTED("Collected"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Which status may an order move to from this one? */
    public boolean canMoveTo(OrderStatus next) {
        switch (this) {
            case PLACED:
                return next == PAID || next == CANCELLED;
            case PAID:
                return next == PREPARING || next == CANCELLED;
            case PREPARING:
                return next == READY;
            case READY:
                return next == COLLECTED;
            default:
                return false; // Collected and Cancelled are final states
        }
    }

    /** A customer may cancel only before the kitchen accepts the order. */
    public boolean isCancellable() {
        return this == PLACED || this == PAID;
    }

    public static OrderStatus fromDb(String value) {
        return OrderStatus.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
