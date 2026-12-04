package cafeteria.model;

/** The four kinds of people who use the system (the actors in our use case diagram). */
public enum Role {
    CUSTOMER("Customer"),
    KITCHEN("Kitchen Staff"),
    CASHIER("Cashier"),
    ADMIN("Admin");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
