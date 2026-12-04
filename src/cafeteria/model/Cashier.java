package cafeteria.model;

import cafeteria.dao.OrderDAO;
import cafeteria.dao.OrderException;
import java.sql.SQLException;
import java.util.List;

/** Handles cash at the counter, hands over ready orders and pays out refunds. */
public class Cashier extends User {

    @Override
    public Role getRole() {
        return Role.CASHIER;
    }

    /** Cash orders are only sent to the kitchen once the cashier has the money. */
    public void confirmPayment(int orderId) throws OrderException {
        new OrderDAO().confirmCashPayment(orderId);
    }

    public void confirmCollection(int orderId) throws OrderException {
        new OrderDAO().updateStatus(orderId, OrderStatus.READY, OrderStatus.COLLECTED);
    }

    public void markRefunded(int orderId) throws OrderException {
        new OrderDAO().markRefunded(orderId);
    }

    public List<Order> pendingCashOrders() throws SQLException {
        return new OrderDAO().findPendingCashOrders();
    }

    public List<Order> readyOrders() throws SQLException {
        return new OrderDAO().findByStatuses(OrderStatus.READY);
    }

    public List<Order> refundsDue() throws SQLException {
        return new OrderDAO().findRefundsDue();
    }
}
