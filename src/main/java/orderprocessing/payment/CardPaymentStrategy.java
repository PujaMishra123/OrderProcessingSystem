package orderprocessing.payment;

/** Fake card charge — logs and approves (replace with real PSP integration in production). */
public final class CardPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentResult authorize(PaymentRequest request) {
        System.out.println(
                "[payment:card] Authorizing card for customer="
                        + request.customerId()
                        + " amount="
                        + request.amount()
                        + " — "
                        + request.description());
        return PaymentResult.approved("Card authorized (fake)");
    }
}
