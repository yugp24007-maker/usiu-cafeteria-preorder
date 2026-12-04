package cafeteria.model;

/** Pays with cash at the counter. The order waits as "Placed" until the cashier confirms the money. */
public class CashPayment extends Payment {

    public CashPayment(double amount) {
        super(amount);
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.CASH;
    }

    @Override
    public boolean processPayment() {
        setStatus(PaymentStatus.PENDING); // nothing is paid yet; the cashier confirms later
        return true;
    }
}
