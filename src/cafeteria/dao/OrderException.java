package cafeteria.dao;

/** A problem with an order that the user should be told about in plain words. */
public class OrderException extends Exception {

    private static final long serialVersionUID = 1L;

    public OrderException(String message) {
        super(message);
    }

    public OrderException(String message, Throwable cause) {
        super(message, cause);
    }
}
