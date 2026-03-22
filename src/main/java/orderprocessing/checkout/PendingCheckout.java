package orderprocessing.checkout;

import java.time.Instant;
import java.util.List;
import orderprocessing.domain.product.Product;

public record PendingCheckout(String customerId, List<Product> lines, Instant expiresAt) {}
