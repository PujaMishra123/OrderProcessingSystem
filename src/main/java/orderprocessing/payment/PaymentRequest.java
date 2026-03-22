package orderprocessing.payment;

import java.util.Objects;

/**
 * Input to a {@link PaymentStrategy} (fake gateway). Immutable {@code record} with named factory
 * methods and an optional {@link Builder} for ad-hoc composition.
 */
public record PaymentRequest(String customerId, double amount, String description) {

    public PaymentRequest {
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(description, "description");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
    }

    /** Payment for a timed checkout session (order row not created yet). */
    public static PaymentRequest forTimedCheckout(String customerId, double amount, String checkoutId) {
        return new PaymentRequest(customerId, amount, "Checkout session " + checkoutId);
    }

    /** Direct cart checkout without a prior reservation. */
    public static PaymentRequest forDirectCartCheckout(String customerId, double amount, int lineCount) {
        return new PaymentRequest(customerId, amount, "Checkout (" + lineCount + " line(s))");
    }

    /** Payment when submitting a pre-built {@link orderprocessing.domain.order.Order}. */
    public static PaymentRequest forSubmitOrder(String customerId, double amount, String orderId) {
        return new PaymentRequest(customerId, amount, "Submit order " + orderId);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String customerId;
        private double amount;
        private String description;

        public Builder customerId(String customerId) {
            this.customerId = customerId;
            return this;
        }

        public Builder amount(double amount) {
            this.amount = amount;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public PaymentRequest build() {
            return new PaymentRequest(customerId, amount, description);
        }
    }
}
