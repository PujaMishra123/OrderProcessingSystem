package orderprocessing.payment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WalletPaymentStrategyTest {

    private final WalletPaymentStrategy strategy = new WalletPaymentStrategy();

    @Test
    void authorize_alwaysApproves() {
        PaymentRequest req = PaymentRequest.forDirectCartCheckout("c1", 1.0, 1);
        PaymentResult r = strategy.authorize(req);
        assertThat(r.success()).isTrue();
    }
}
