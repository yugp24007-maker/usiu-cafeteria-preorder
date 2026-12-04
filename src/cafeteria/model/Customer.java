package cafeteria.model;

import cafeteria.dao.OrderDAO;
import cafeteria.dao.OrderException;
import java.sql.SQLException;
import java.util.List;

/** A student or staff member who orders food. */
public class Customer extends User {

    private String studentId;

    @Override
    public Role getRole() {
        return Role.CUSTOMER;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    /** Saves the order (and its payment) in the database. Returns the new order number. */
    public int placeOrder(Order order, Payment payment) throws OrderException {
        order.setCustomerId(getUserId());
        order.setCustomerName(getName());
        return new OrderDAO().placeOrder(order, payment);
    }

    /**
     * Cancels one of this customer's orders, allowed only before the kitchen starts it.
     * Returns true when the order was already paid, meaning a refund is now due.
     */
    public boolean cancelOrder(int orderId) throws OrderException {
        return new OrderDAO().cancelOrder(orderId, getUserId());
    }

    /** Changes the lines of an order that is still unpaid. */
    public void modifyOrder(int orderId, java.util.List<OrderItem> newItems) throws OrderException {
        new OrderDAO().modifyOrder(orderId, getUserId(), newItems);
    }

    public List<Order> viewHistory() throws SQLException {
        return new OrderDAO().findByCustomer(getUserId());
    }
}
