package orderprocessing.payment;

/** Outcome of a fake payment authorization. */
public record PaymentResult(boolean success, String message) {

    public static PaymentResult approved(String message) {
        return new PaymentResult(true, message);
    }

    public static PaymentResult declined(String message) {
        return new PaymentResult(false, message);
    }
}
