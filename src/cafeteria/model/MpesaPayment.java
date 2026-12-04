package cafeteria.model;

import cafeteria.util.Validator;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * Pays with M-Pesa. In this coursework version the call to Safaricom is SIMULATED:
 * the customer approves the prompt in a dialog and we create a made-up reference code.
 * A real system would call the Safaricom Daraja API (STK Push) inside processPayment().
 */
public class MpesaPayment extends Payment {

    private String phone;

    public MpesaPayment(double amount, String phone) {
        super(amount);
        this.phone = phone;
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.MPESA;
    }

    @Override
    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public boolean processPayment() {
        String normalized = Validator.normalizePhone(phone == null ? "" : phone);
        if (normalized == null) {
            return false; // not a valid Kenyan number
        }
        phone = normalized;
        setReference(newReference());
        setStatus(PaymentStatus.PAID);
        setPaidAt(LocalDateTime.now());
        return true;
    }

    private static String newReference() {
        String letters = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder("SIM");
        for (int i = 0; i < 7; i++) {
            sb.append(letters.charAt(random.nextInt(letters.length())));
        }
        return sb.toString();
    }
}
