package cafeteria.dao;

import cafeteria.model.Order;
import cafeteria.model.OrderItem;
import cafeteria.model.OrderStatus;
import cafeteria.model.Payment;
import cafeteria.model.PaymentFactory;
import cafeteria.model.PaymentMethod;
import cafeteria.model.PaymentStatus;
import cafeteria.model.SalesReport;
import cafeteria.util.OrderEventBus;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for orders, order items and payments.
 * Placing, changing and cancelling an order touch several tables, so they run as a
 * TRANSACTION: either every step is saved (commit) or none of them is (rollback).
 */
public class OrderDAO {

    private static final String SALES_STATUSES = "('PAID','PREPARING','READY','COLLECTED')";

    private static final String BASE_SELECT =
            "SELECT o.order_id, o.customer_id, u.full_name, o.status, o.total, o.created_at, "
            + "p.payment_id, p.method, p.status AS pay_status, p.amount, p.phone, p.reference, p.paid_at, "
            + "(SELECT GROUP_CONCAT(CONCAT(oi.quantity, ' x ', mi.name) SEPARATOR ', ') "
            + "   FROM order_items oi JOIN menu_items mi ON mi.item_id = oi.item_id "
            + "   WHERE oi.order_id = o.order_id) AS summary "
            + "FROM orders o JOIN users u ON u.user_id = o.customer_id "
            + "LEFT JOIN payments p ON p.order_id = o.order_id ";

    private Connection cn() throws SQLException {
        return DBConnection.getInstance().get();
    }

    private static Timestamp now() {
        return Timestamp.valueOf(LocalDateTime.now());
    }

    // ------------------------------------------------------------------ reading

    private static Order map(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setOrderId(rs.getInt("order_id"));
        o.setCustomerId(rs.getInt("customer_id"));
        o.setCustomerName(rs.getString("full_name"));
        o.setStatus(OrderStatus.fromDb(rs.getString("status")));
        o.setTotal(rs.getDouble("total"));
        o.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        o.setSummary(rs.getString("summary"));
        String method = rs.getString("method");
        if (method != null) {
            Timestamp paid = rs.getTimestamp("paid_at");
            Payment p = PaymentFactory.fromDb(PaymentMethod.fromDb(method), rs.getDouble("amount"),
                    PaymentStatus.fromDb(rs.getString("pay_status")), rs.getString("phone"),
                    rs.getString("reference"), paid == null ? null : paid.toLocalDateTime());
            p.setPaymentId(rs.getInt("payment_id"));
            p.setOrderId(o.getOrderId());
            o.setPayment(p);
        }
        return o;
    }

    private List<Order> query(String whereAndOrder, Object... params) throws SQLException {
        List<Order> list = new ArrayList<>();
        try (PreparedStatement ps = cn().prepareStatement(BASE_SELECT + whereAndOrder)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public List<Order> findByCustomer(int customerId) throws SQLException {
        return query("WHERE o.customer_id = ? ORDER BY o.created_at DESC", customerId);
    }

    public List<Order> findAll() throws SQLException {
        return query("ORDER BY o.created_at DESC");
    }

    /** Orders in any of the given statuses, oldest first (so the kitchen cooks in the order they arrived). */
    public List<Order> findByStatuses(OrderStatus... statuses) throws SQLException {
        StringBuilder marks = new StringBuilder();
        Object[] params = new Object[statuses.length];
        for (int i = 0; i < statuses.length; i++) {
            marks.append(i == 0 ? "?" : ",?");
            params[i] = statuses[i].name();
        }
        return query("WHERE o.status IN (" + marks + ") ORDER BY o.created_at ASC", params);
    }

    public List<Order> findPendingCashOrders() throws SQLException {
        return query("WHERE o.status = 'PLACED' AND p.method = 'CASH' ORDER BY o.created_at ASC");
    }

    public List<Order> findRefundsDue() throws SQLException {
        return query("WHERE p.status = 'REFUND_DUE' ORDER BY o.updated_at ASC");
    }

    /** One order with all its lines. Returns null when there is no such order. */
    public Order findById(int orderId) throws SQLException {
        List<Order> found = query("WHERE o.order_id = ?", orderId);
        if (found.isEmpty()) {
            return null;
        }
        Order o = found.get(0);
        String sql = "SELECT oi.item_id, mi.name, oi.quantity, oi.unit_price FROM order_items oi "
                + "JOIN menu_items mi ON mi.item_id = oi.item_id WHERE oi.order_id = ? ORDER BY oi.order_item_id";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    o.getItems().add(new OrderItem(rs.getInt("item_id"), rs.getString("name"),
                            rs.getInt("quantity"), rs.getDouble("unit_price")));
                }
            }
        }
        return o;
    }

    // ------------------------------------------------------------------ creating

    /** Makes sure every item is still on the menu (and locks the rows while the order is saved). */
    private void checkAvailable(Connection cn, List<OrderItem> items) throws SQLException, OrderException {
        for (OrderItem line : items) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT available, archived FROM menu_items WHERE item_id = ? FOR UPDATE")) {
                ps.setInt(1, line.getItemId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt("available") != 1 || rs.getInt("archived") == 1) {
                        throw new OrderException(line.getItemName() + " is no longer available. Please remove it from your cart.");
                    }
                }
            }
        }
    }

    private void insertItems(Connection cn, int orderId, List<OrderItem> items) throws SQLException {
        String sql = "INSERT INTO order_items (order_id, item_id, quantity, unit_price) VALUES (?,?,?,?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            for (OrderItem line : items) {
                ps.setInt(1, orderId);
                ps.setInt(2, line.getItemId());
                ps.setInt(3, line.getQuantity());
                ps.setDouble(4, line.getUnitPrice());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** CREATE: saves the order, its lines and its payment in one transaction. Returns the order number. */
    public int placeOrder(Order order, Payment payment) throws OrderException {
        if (order.getItems().isEmpty()) {
            throw new OrderException("Your cart is empty.");
        }
        order.calculateTotal();
        payment.setAmount(order.getTotal());
        Connection cn = null;
        boolean oldAutoCommit = true;
        try {
            cn = cn();
            oldAutoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            checkAvailable(cn, order.getItems());

            OrderStatus status = payment.getStatus() == PaymentStatus.PAID ? OrderStatus.PAID : OrderStatus.PLACED;
            int orderId;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO orders (customer_id, status, total, created_at, updated_at) VALUES (?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, order.getCustomerId());
                ps.setString(2, status.name());
                ps.setDouble(3, order.getTotal());
                ps.setTimestamp(4, now());
                ps.setTimestamp(5, now());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    orderId = keys.getInt(1);
                }
            }
            insertItems(cn, orderId, order.getItems());

            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO payments (order_id, method, amount, status, phone, reference, paid_at) "
                    + "VALUES (?,?,?,?,?,?,?)")) {
                ps.setInt(1, orderId);
                ps.setString(2, payment.getMethod().name());
                ps.setDouble(3, payment.getAmount());
                ps.setString(4, payment.getStatus().name());
                ps.setString(5, payment.getPhone());
                ps.setString(6, payment.getReference());
                if (payment.getPaidAt() == null) {
                    ps.setNull(7, Types.TIMESTAMP);
                } else {
                    ps.setTimestamp(7, Timestamp.valueOf(payment.getPaidAt()));
                }
                ps.executeUpdate();
            }
            cn.commit();

            order.setOrderId(orderId);
            order.setStatus(status);
            order.setPayment(payment);
            payment.setOrderId(orderId);
            OrderEventBus.getInstance().fire(orderId, status);
            return orderId;
        } catch (OrderException ex) {
            rollback(cn);
            throw ex;
        } catch (SQLException ex) {
            rollback(cn);
            throw new OrderException("The order could not be saved: " + ex.getMessage(), ex);
        } finally {
            restoreAutoCommit(cn, oldAutoCommit);
        }
    }

    // ------------------------------------------------------------------ updating

    /** UPDATE: replaces the lines of an order. Only allowed while the order is still unpaid ("Placed"). */
    public void modifyOrder(int orderId, int customerId, List<OrderItem> newItems) throws OrderException {
        if (newItems.isEmpty()) {
            throw new OrderException("An order needs at least one item. Cancel the order instead.");
        }
        Connection cn = null;
        boolean oldAutoCommit = true;
        try {
            cn = cn();
            oldAutoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT status FROM orders WHERE order_id = ? AND customer_id = ? FOR UPDATE")) {
                ps.setInt(1, orderId);
                ps.setInt(2, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new OrderException("This order was not found.");
                    }
                    if (OrderStatus.fromDb(rs.getString(1)) != OrderStatus.PLACED) {
                        throw new OrderException("This order is already paid or in the kitchen, so it can no longer be changed.");
                    }
                }
            }
            checkAvailable(cn, newItems);
            try (PreparedStatement ps = cn.prepareStatement("DELETE FROM order_items WHERE order_id = ?")) {
                ps.setInt(1, orderId);
                ps.executeUpdate();
            }
            insertItems(cn, orderId, newItems);
            double total = 0;
            for (OrderItem line : newItems) {
                total += line.getSubtotal();
            }
            total = Math.round(total * 100.0) / 100.0;
            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE orders SET total = ?, updated_at = ? WHERE order_id = ?")) {
                ps.setDouble(1, total);
                ps.setTimestamp(2, now());
                ps.setInt(3, orderId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = cn.prepareStatement("UPDATE payments SET amount = ? WHERE order_id = ?")) {
                ps.setDouble(1, total);
                ps.setInt(2, orderId);
                ps.executeUpdate();
            }
            cn.commit();
            OrderEventBus.getInstance().fire(orderId, OrderStatus.PLACED);
        } catch (OrderException ex) {
            rollback(cn);
            throw ex;
        } catch (SQLException ex) {
            rollback(cn);
            throw new OrderException("The order could not be changed: " + ex.getMessage(), ex);
        } finally {
            restoreAutoCommit(cn, oldAutoCommit);
        }
    }

    /**
     * Moves an order to the next step of its life. The WHERE status = from part makes sure two
     * people cannot move the same order at the same moment.
     */
    public void updateStatus(int orderId, OrderStatus from, OrderStatus to) throws OrderException {
        if (!from.canMoveTo(to)) {
            throw new OrderException("An order cannot go from " + from.label() + " to " + to.label() + ".");
        }
        try (PreparedStatement ps = cn().prepareStatement(
                "UPDATE orders SET status = ?, updated_at = ? WHERE order_id = ? AND status = ?")) {
            ps.setString(1, to.name());
            ps.setTimestamp(2, now());
            ps.setInt(3, orderId);
            ps.setString(4, from.name());
            if (ps.executeUpdate() == 0) {
                throw new OrderException("This order was changed by someone else. Please refresh the list.");
            }
        } catch (SQLException ex) {
            throw new OrderException("The status could not be changed: " + ex.getMessage(), ex);
        }
        OrderEventBus.getInstance().fire(orderId, to);
    }

    /** The cashier has received the cash: the order is paid and goes to the kitchen. */
    public void confirmCashPayment(int orderId) throws OrderException {
        Connection cn = null;
        boolean oldAutoCommit = true;
        try {
            cn = cn();
            oldAutoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE orders SET status = 'PAID', updated_at = ? WHERE order_id = ? AND status = 'PLACED'")) {
                ps.setTimestamp(1, now());
                ps.setInt(2, orderId);
                if (ps.executeUpdate() == 0) {
                    throw new OrderException("This order is no longer waiting for a cash payment.");
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE payments SET status = 'PAID', paid_at = ? WHERE order_id = ? AND method = 'CASH'")) {
                ps.setTimestamp(1, now());
                ps.setInt(2, orderId);
                if (ps.executeUpdate() == 0) {
                    throw new OrderException("This is not a cash order.");
                }
            }
            cn.commit();
            OrderEventBus.getInstance().fire(orderId, OrderStatus.PAID);
        } catch (OrderException ex) {
            rollback(cn);
            throw ex;
        } catch (SQLException ex) {
            rollback(cn);
            throw new OrderException("The payment could not be confirmed: " + ex.getMessage(), ex);
        } finally {
            restoreAutoCommit(cn, oldAutoCommit);
        }
    }

    public void markRefunded(int orderId) throws OrderException {
        try (PreparedStatement ps = cn().prepareStatement(
                "UPDATE payments SET status = 'REFUNDED' WHERE order_id = ? AND status = 'REFUND_DUE'")) {
            ps.setInt(1, orderId);
            if (ps.executeUpdate() == 0) {
                throw new OrderException("There is no refund waiting for this order.");
            }
        } catch (SQLException ex) {
            throw new OrderException("The refund could not be recorded: " + ex.getMessage(), ex);
        }
        OrderEventBus.getInstance().fire(orderId, OrderStatus.CANCELLED);
    }

    // ------------------------------------------------------------------ deleting (cancelling)

    /**
     * DELETE (cancel): allowed only before the kitchen starts cooking.
     * Returns true when the customer had already paid, so a refund is now due.
     * Pass customerId 0 to skip the "is this your order?" check (for staff).
     */
    public boolean cancelOrder(int orderId, int customerId) throws OrderException {
        Connection cn = null;
        boolean oldAutoCommit = true;
        try {
            cn = cn();
            oldAutoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT status, customer_id FROM orders WHERE order_id = ? FOR UPDATE")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new OrderException("This order was not found.");
                    }
                    if (customerId > 0 && rs.getInt("customer_id") != customerId) {
                        throw new OrderException("This order belongs to another customer.");
                    }
                    if (!OrderStatus.fromDb(rs.getString("status")).isCancellable()) {
                        throw new OrderException("The kitchen has already started this order, so it can no longer be cancelled.");
                    }
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE orders SET status = 'CANCELLED', updated_at = ? WHERE order_id = ?")) {
                ps.setTimestamp(1, now());
                ps.setInt(2, orderId);
                ps.executeUpdate();
            }
            boolean refundDue;
            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE payments SET status = 'REFUND_DUE' WHERE order_id = ? AND status = 'PAID'")) {
                ps.setInt(1, orderId);
                refundDue = ps.executeUpdate() > 0;
            }
            cn.commit();
            OrderEventBus.getInstance().fire(orderId, OrderStatus.CANCELLED);
            return refundDue;
        } catch (OrderException ex) {
            rollback(cn);
            throw ex;
        } catch (SQLException ex) {
            rollback(cn);
            throw new OrderException("The order could not be cancelled: " + ex.getMessage(), ex);
        } finally {
            restoreAutoCommit(cn, oldAutoCommit);
        }
    }

    // ------------------------------------------------------------------ reports

    public SalesReport salesReport(LocalDate from, LocalDate to) throws SQLException {
        SalesReport r = new SalesReport();
        r.from = from;
        r.to = to;
        Timestamp start = Timestamp.valueOf(from.atStartOfDay());
        Timestamp end = Timestamp.valueOf(to.plusDays(1).atStartOfDay());
        Connection cn = cn();

        try (PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*), COALESCE(SUM(total), 0) FROM orders "
                + "WHERE status IN " + SALES_STATUSES + " AND created_at >= ? AND created_at < ?")) {
            ps.setTimestamp(1, start);
            ps.setTimestamp(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r.orderCount = rs.getInt(1);
                    r.totalSales = rs.getDouble(2);
                }
            }
        }
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT COUNT(*) FROM orders WHERE status = 'CANCELLED' AND created_at >= ? AND created_at < ?")) {
            ps.setTimestamp(1, start);
            ps.setTimestamp(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r.cancelledCount = rs.getInt(1);
                }
            }
        }
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            r.dailySales.put(d, 0.0);
        }
        try (PreparedStatement ps = cn.prepareStatement("SELECT DATE(created_at) AS d, SUM(total) AS t FROM orders "
                + "WHERE status IN " + SALES_STATUSES + " AND created_at >= ? AND created_at < ? "
                + "GROUP BY DATE(created_at)")) {
            ps.setTimestamp(1, start);
            ps.setTimestamp(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("d");
                    if (d != null) {
                        r.dailySales.put(d.toLocalDate(), rs.getDouble("t"));
                    }
                }
            }
        }
        try (PreparedStatement ps = cn.prepareStatement("SELECT p.method, COALESCE(SUM(o.total), 0) FROM orders o "
                + "JOIN payments p ON p.order_id = o.order_id WHERE o.status IN " + SALES_STATUSES
                + " AND o.created_at >= ? AND o.created_at < ? GROUP BY p.method")) {
            ps.setTimestamp(1, start);
            ps.setTimestamp(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if ("MPESA".equals(rs.getString(1))) {
                        r.mpesaSales = rs.getDouble(2);
                    } else {
                        r.cashSales = rs.getDouble(2);
                    }
                }
            }
        }
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT mi.name, SUM(oi.quantity) AS qty, SUM(oi.quantity * oi.unit_price) AS revenue "
                + "FROM order_items oi JOIN orders o ON o.order_id = oi.order_id "
                + "JOIN menu_items mi ON mi.item_id = oi.item_id "
                + "WHERE o.status IN " + SALES_STATUSES + " AND o.created_at >= ? AND o.created_at < ? "
                + "GROUP BY mi.item_id, mi.name ORDER BY qty DESC, revenue DESC LIMIT 5")) {
            ps.setTimestamp(1, start);
            ps.setTimestamp(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.topItems.add(new SalesReport.TopItem(rs.getString(1), rs.getInt(2), rs.getDouble(3)));
                }
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ transaction helpers

    private static void rollback(Connection cn) {
        try {
            if (cn != null) {
                cn.rollback();
            }
        } catch (SQLException ignored) {
            // the original error is more useful to the user than this one
        }
    }

    private static void restoreAutoCommit(Connection cn, boolean value) {
        try {
            if (cn != null) {
                cn.setAutoCommit(value);
            }
        } catch (SQLException ignored) {
            // connection will be replaced on the next call if it is broken
        }
    }
}
