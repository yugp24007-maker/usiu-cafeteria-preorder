package cafeteria.ui;

import cafeteria.model.Cashier;
import cafeteria.model.OrderStatus;

/** The cashier's window: confirm cash, hand over ready orders, pay out refunds. */
public class CashierFrame extends DashboardFrame {

    public CashierFrame(Cashier cashier) {
        super(cashier, "Cashier");

        OrderActionPanel cash = new OrderActionPanel("Cash payments",
                "Customers who chose to pay cash. Take the money, then confirm so the kitchen can start.",
                cashier::pendingCashOrders);
        cash.addAction("Confirm cash received", true, o -> o.getStatus() == OrderStatus.PLACED,
                "Confirm that you received the cash for order {order}?", o -> cashier.confirmPayment(o.getOrderId()));
        cash.addRefreshButton();

        OrderActionPanel collect = new OrderActionPanel("Collection",
                "Ready orders. Hand the food over, then mark it collected.", cashier::readyOrders);
        collect.addAction("Mark collected", true, o -> o.getStatus() == OrderStatus.READY,
                "Hand over order {order} to the customer?", o -> cashier.confirmCollection(o.getOrderId()));
        collect.addRefreshButton();

        OrderActionPanel refunds = new OrderActionPanel("Refunds",
                "Cancelled orders that were already paid. Give the money back, then confirm.", cashier::refundsDue);
        refunds.addAction("Refund paid out", true, o -> true,
                "Have you refunded the customer for order {order}?", o -> cashier.markRefunded(o.getOrderId()));
        refunds.addRefreshButton();

        addTab("Cash payments", cash);
        addTab("Collection", collect);
        addTab("Refunds", refunds);
        every(5000, this::loadSelected);
        loadSelected();
    }
}
