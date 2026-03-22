package orderprocessing.checkout;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** JSON shape stored in Redis under {@code checkout:session:{id}}. */
public record CheckoutSessionPayload(
        @JsonProperty("customerId") String customerId,
        @JsonProperty("expiresAtEpochMilli") long expiresAtEpochMilli,
        @JsonProperty("lines") List<CheckoutLinePayload> lines) {}
