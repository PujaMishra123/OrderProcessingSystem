package orderprocessing.payment;

/** Fake wallet debit — logs and approves. */
public final class WalletPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentResult authorize(PaymentRequest request) {
        System.out.println(
                "[payment:wallet] Debiting wallet customer="
                        + request.customerId()
                        + " amount="
                        + request.amount()
                        + " — "
                        + request.description());
        return PaymentResult.approved("Wallet debited (fake)");
    }
}
