package orderprocessing.payment;

/** Fake gateway that sleeps before approving (for expiry-after-payment demos). */
public final class SlowPaymentStrategy implements PaymentStrategy {

    private final long delayMillis;

    public SlowPaymentStrategy(long delayMillis) {
        this.delayMillis = delayMillis;
    }

    @Override
    public PaymentResult authorize(PaymentRequest request) {
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentResult.declined("Payment interrupted");
        }
        return PaymentResult.approved("Slow authorize OK (fake)");
    }
}
