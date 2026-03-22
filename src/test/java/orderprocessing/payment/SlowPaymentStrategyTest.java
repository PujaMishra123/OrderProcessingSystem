package orderprocessing.payment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SlowPaymentStrategyTest {

    @Test
    void authorize_withZeroDelay_approves() {
        SlowPaymentStrategy strategy = new SlowPaymentStrategy(0);
        PaymentResult r = strategy.authorize(PaymentRequest.forDirectCartCheckout("c", 1.0, 1));
        assertThat(r.success()).isTrue();
    }
}
