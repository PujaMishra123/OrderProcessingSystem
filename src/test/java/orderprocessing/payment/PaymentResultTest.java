package orderprocessing.payment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PaymentResultTest {

    @Test
    void approved_isSuccessful() {
        PaymentResult r = PaymentResult.approved("ok");
        assertThat(r.success()).isTrue();
        assertThat(r.message()).isEqualTo("ok");
    }

    @Test
    void declined_isNotSuccessful() {
        PaymentResult r = PaymentResult.declined("no");
        assertThat(r.success()).isFalse();
        assertThat(r.message()).isEqualTo("no");
    }
}
