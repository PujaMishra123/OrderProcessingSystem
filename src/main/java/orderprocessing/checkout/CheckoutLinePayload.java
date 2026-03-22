package orderprocessing.checkout;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CheckoutLinePayload(
        @JsonProperty("sku") String sku,
        @JsonProperty("name") String name,
        @JsonProperty("price") double price,
        @JsonProperty("quantity") int quantity,
        @JsonProperty("category") String category,
        @JsonProperty("warrantyMonths") Integer warrantyMonths) {}
