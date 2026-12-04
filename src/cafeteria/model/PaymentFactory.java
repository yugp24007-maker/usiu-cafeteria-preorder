package cafeteria.model;

import java.time.LocalDateTime;

/** Factory pattern: builds the right Payment object so the rest of the code never uses "new MpesaPayment" directly. */
public final class PaymentFactory {

    private PaymentFactory() {
    }

    public static Payment create(PaymentMethod method, double amount, String phone) {
        if (method == PaymentMethod.MPESA) {
            return new MpesaPayment(amount, phone);
        }
        return new CashPayment(amount);
    }

    /** Rebuilds a Payment from a database row. */
    public static Payment fromDb(PaymentMethod method, double amount, PaymentStatus status,
            String phone, String reference, LocalDateTime paidAt) {
        Payment p = create(method, amount, phone);
        p.setStatus(status);
        p.setReference(reference);
        p.setPaidAt(paidAt);
        return p;
    }
}
