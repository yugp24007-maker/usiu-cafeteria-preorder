package cafeteria.model;

/** Factory pattern: creates the right kind of User object for a role stored in the database. */
public final class UserFactory {

    private UserFactory() {
    }

    public static User create(Role role) {
        switch (role) {
            case KITCHEN:
                return new KitchenStaff();
            case CASHIER:
                return new Cashier();
            case ADMIN:
                return new Admin();
            default:
                return new Customer();
        }
    }
}
