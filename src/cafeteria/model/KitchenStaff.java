package cafeteria.model;

import cafeteria.dao.OrderDAO;
import cafeteria.dao.OrderException;
import java.sql.SQLException;
import java.util.List;

/** Cooks the food: sees the queue of paid orders and moves them along. */
public class KitchenStaff extends User {

    @Override
    public Role getRole() {
        return Role.KITCHEN;
    }

    /** Paid orders waiting to be cooked, plus the ones being cooked now. Oldest first. */
    public List<Order> viewQueue() throws SQLException {
        return new OrderDAO().findByStatuses(OrderStatus.PAID, OrderStatus.PREPARING);
    }

    public List<Order> viewReady() throws SQLException {
        return new OrderDAO().findByStatuses(OrderStatus.READY);
    }

    public void updateOrderStatus(int orderId, OrderStatus from, OrderStatus to) throws OrderException {
        new OrderDAO().updateStatus(orderId, from, to);
    }
}
