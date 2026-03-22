package orderprocessing.payment;

/**
 * Strategy for taking payment (fake implementation). Order placement only proceeds after
 * {@link PaymentResult#success()} is true.
 */
public interface PaymentStrategy {

    PaymentResult authorize(PaymentRequest request);

    /** Called when checkout expires after a successful authorize, or if order persist fails after pay. */
    default void refund(PaymentRequest request) {
        System.out.println(
                "[payment] Simulated refund amount=" + request.amount() + " customer=" + request.customerId());
    }
}
