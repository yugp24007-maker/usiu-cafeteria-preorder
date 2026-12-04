package cafeteria.model;

import java.time.LocalDateTime;

/**
 * Abstract parent of MpesaPayment and CashPayment. We never create a plain Payment;
 * the Order just calls processPayment() and each subclass does it in its own way (polymorphism).
 */
public abstract class Payment {

    private int paymentId;
    private int orderId;
    private double amount;
    private PaymentStatus status = PaymentStatus.PENDING;
    private LocalDateTime paidAt;
    private String reference;

    protected Payment(double amount) {
        this.amount = amount;
    }

    public abstract PaymentMethod getMethod();

    /** Runs the payment step. Returns true when the order may go ahead. */
    public abstract boolean processPayment();

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    /** The phone number for M-Pesa payments; other payment types have none. */
    public String getPhone() {
        return null;
    }
}
