package orderprocessing.inventory;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import orderprocessing.domain.product.Product;

public interface InventoryTable {

    int getOnHand(String sku);

    int getReserved(String sku);

    int getAvailable(String sku);

    Set<String> allSkus();

    void setQuantity(String sku, int quantity);

    void reserveCheckout(String checkoutId, String customerId, Instant expiresAt, List<Product> lines);

    void releaseCheckout(String checkoutId);

    void commitReservedPlacedOrder(String checkoutId, List<Product> lines);

    void commitDeductionForPlacedOrder(List<Product> lines);

    void restoreForCancelledOrder(List<Product> lines);
}
