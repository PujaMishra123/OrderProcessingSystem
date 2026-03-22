package orderprocessing.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PaymentRequestTest {

    @Test
    void forTimedCheckout_buildsDescriptionWithCheckoutId() {
        PaymentRequest r = PaymentRequest.forTimedCheckout("c1", 42.5, "chk-99");
        assertThat(r.customerId()).isEqualTo("c1");
        assertThat(r.amount()).isEqualTo(42.5);
        assertThat(r.description()).contains("chk-99");
    }

    @Test
    void forDirectCartCheckout_includesLineCount() {
        PaymentRequest r = PaymentRequest.forDirectCartCheckout("c1", 10.0, 3);
        assertThat(r.description()).contains("3");
    }

    @Test
    void forSubmitOrder_includesOrderId() {
        PaymentRequest r = PaymentRequest.forSubmitOrder("c1", 5.0, "ord-1");
        assertThat(r.description()).contains("ord-1");
    }

    @Test
    void rejectsNegativeAmount() {
        assertThatThrownBy(() -> new PaymentRequest("c", -0.01, "d")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void builder_buildsRequest() {
        PaymentRequest r =
                PaymentRequest.builder().customerId("x").amount(1.0).description("d").build();
        assertThat(r.customerId()).isEqualTo("x");
        assertThat(r.amount()).isEqualTo(1.0);
        assertThat(r.description()).isEqualTo("d");
    }
}
