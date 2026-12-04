package cafeteria.ui;

import cafeteria.model.KitchenStaff;
import cafeteria.model.OrderStatus;

/** The kitchen's window: the queue of paid orders, start cooking, mark ready. */
public class KitchenFrame extends DashboardFrame {

    public KitchenFrame(KitchenStaff staff) {
        super(staff, "Kitchen");
        OrderActionPanel queue = new OrderActionPanel("Kitchen queue",
                "Paid orders appear here, oldest first. Cooking only starts after payment.",
                staff::viewQueue);
        queue.addAction("Start preparing", true, o -> o.getStatus() == OrderStatus.PAID, null,
                o -> staff.updateOrderStatus(o.getOrderId(), OrderStatus.PAID, OrderStatus.PREPARING));
        queue.addAction("Mark ready", true, o -> o.getStatus() == OrderStatus.PREPARING,
                "Order {order} is cooked and ready for collection?",
                o -> staff.updateOrderStatus(o.getOrderId(), OrderStatus.PREPARING, OrderStatus.READY));
        queue.addRefreshButton();

        OrderActionPanel ready = new OrderActionPanel("Ready for collection",
                "These orders are waiting at the counter for the customer.", staff::viewReady);
        ready.addRefreshButton();

        addTab("Queue", queue);
        addTab("Ready", ready);
        every(5000, this::loadSelected);
        loadSelected();
    }
}
