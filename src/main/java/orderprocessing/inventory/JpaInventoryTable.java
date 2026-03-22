package orderprocessing.inventory;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import orderprocessing.domain.product.Product;
import orderprocessing.entity.InventorySkuEntity;
import orderprocessing.checkout.CheckoutSessionRedisStore;
import orderprocessing.exception.InsufficientStockException;
import orderprocessing.redis.RedisLockService;
import orderprocessing.repository.InventorySkuEntityRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class JpaInventoryTable implements InventoryTable {

    private final InventorySkuEntityRepository skus;
    private final RedisLockService redisLock;
    private final CheckoutSessionRedisStore checkoutSessionRedis;
    private final TransactionTemplate transactionTemplate;

    public JpaInventoryTable(
            InventorySkuEntityRepository skus,
            RedisLockService redisLock,
            CheckoutSessionRedisStore checkoutSessionRedis,
            TransactionTemplate transactionTemplate) {
        this.skus = skus;
        this.redisLock = redisLock;
        this.checkoutSessionRedis = checkoutSessionRedis;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public int getOnHand(String sku) {
        return skus.findById(sku).map(InventorySkuEntity::getOnHand).orElse(0);
    }

    @Override
    public int getReserved(String sku) {
        return checkoutSessionRedis.getReservedQuantityForSku(sku);
    }

    @Override
    public int getAvailable(String sku) {
        return getOnHand(sku) - getReserved(sku);
    }

    @Override
    public Set<String> allSkus() {
        return skus.findAll().stream().map(InventorySkuEntity::getSku).collect(Collectors.toSet());
    }

    @Override
    public void setQuantity(String sku, int quantity) {
        redisLock.runWithInventoryLock(
                () ->
                        transactionTemplate.executeWithoutResult(
                                s -> {
                                    if (quantity < 0) {
                                        throw new IllegalArgumentException("quantity must not be negative");
                                    }
                                    int reserved = getReserved(sku);
                                    if (quantity < reserved) {
                                        throw new IllegalStateException(
                                                "Cannot set on-hand below reserved amount for "
                                                        + sku
                                                        + " (reserved="
                                                        + reserved
                                                        + ")");
                                    }
                                    skus.findById(sku)
                                            .map(
                                                    row -> {
                                                        row.setOnHand(quantity);
                                                        return skus.save(row);
                                                    })
                                            .orElseGet(() -> skus.save(new InventorySkuEntity(sku, quantity)));
                                }));
    }

    @Override
    public void reserveCheckout(String checkoutId, String customerId, Instant expiresAt, List<Product> lines) {
        redisLock.runWithInventoryLock(
                () ->
                        transactionTemplate.executeWithoutResult(
                                status -> {
                                    if (checkoutSessionRedis.reservationRecordExists(checkoutId)) {
                                        throw new IllegalStateException("Checkout id already reserved: " + checkoutId);
                                    }
                                    Map<String, Integer> need = mergeQuantities(lines);
                                    for (Map.Entry<String, Integer> e : need.entrySet()) {
                                        String sku = e.getKey();
                                        int qty = e.getValue();
                                        InventorySkuEntity row =
                                                skus.findById(sku)
                                                        .orElseThrow(
                                                                () ->
                                                                        new InsufficientStockException(
                                                                                "Unknown SKU (not in inventory): "
                                                                                        + sku));
                                        int available = row.getOnHand() - getReserved(sku);
                                        if (available < qty) {
                                            throw new InsufficientStockException(
                                                    "Insufficient available stock for "
                                                            + sku
                                                            + ": need "
                                                            + qty
                                                            + ", available "
                                                            + available);
                                        }
                                    }
                                    checkoutSessionRedis.save(checkoutId, customerId, expiresAt, lines);
                                }));
    }

    @Override
    public void releaseCheckout(String checkoutId) {
        redisLock.runWithInventoryLock(
                () ->
                        transactionTemplate.executeWithoutResult(
                                s -> checkoutSessionRedis.delete(checkoutId)));
    }

    @Override
    public void commitReservedPlacedOrder(String checkoutId, List<Product> lines) {
        redisLock.runWithInventoryLock(
                () ->
                        transactionTemplate.executeWithoutResult(
                                s -> {
                                    Map<String, Integer> held = checkoutSessionRedis.getReservationQuantities(checkoutId);
                                    if (held.isEmpty()) {
                                        throw new IllegalStateException(
                                                "No checkout reservation for " + checkoutId);
                                    }
                                    Map<String, Integer> actual = mergeQuantities(lines);
                                    if (!held.equals(actual)) {
                                        throw new IllegalStateException(
                                                "Reservation does not match order lines for checkout " + checkoutId);
                                    }
                                    for (Map.Entry<String, Integer> e : actual.entrySet()) {
                                        String sku = e.getKey();
                                        int qty = e.getValue();
                                        InventorySkuEntity row =
                                                skus.findById(sku)
                                                        .orElseThrow(
                                                                () ->
                                                                        new IllegalStateException(
                                                                                "Missing on-hand bucket for " + sku));
                                        row.setOnHand(row.getOnHand() - qty);
                                        skus.save(row);
                                    }
                                    checkoutSessionRedis.delete(checkoutId);
                                }));
    }

    @Override
    public void commitDeductionForPlacedOrder(List<Product> lines) {
        redisLock.runWithInventoryLock(
                () ->
                        transactionTemplate.executeWithoutResult(
                                s -> {
                                    assertAllLinesFulfillableAgainstOnHand(lines);
                                    for (Product p : lines) {
                                        InventorySkuEntity row =
                                                skus.findById(p.getSku())
                                                        .orElseThrow(
                                                                () ->
                                                                        new InsufficientStockException(
                                                                                "Unknown SKU (not in inventory): "
                                                                                        + p.getSku()));
                                        row.setOnHand(row.getOnHand() - p.getQuantity());
                                        skus.save(row);
                                    }
                                }));
    }

    @Override
    public void restoreForCancelledOrder(List<Product> lines) {
        redisLock.runWithInventoryLock(
                () ->
                        transactionTemplate.executeWithoutResult(
                                s -> {
                                    for (Product p : lines) {
                                        skus.findById(p.getSku())
                                                .ifPresent(
                                                        row -> {
                                                            row.setOnHand(row.getOnHand() + p.getQuantity());
                                                            skus.save(row);
                                                        });
                                    }
                                }));
    }

    private static Map<String, Integer> mergeQuantities(List<Product> lines) {
        Map<String, Integer> m = new HashMap<>();
        for (Product p : lines) {
            m.merge(p.getSku(), p.getQuantity(), Integer::sum);
        }
        return m;
    }

    private void assertAllLinesFulfillableAgainstOnHand(List<Product> lines) {
        Map<String, Integer> need = mergeQuantities(lines);
        for (Map.Entry<String, Integer> e : need.entrySet()) {
            String sku = e.getKey();
            int qty = e.getValue();
            InventorySkuEntity row =
                    skus.findById(sku)
                            .orElseThrow(
                                    () -> new InsufficientStockException("Unknown SKU (not in inventory): " + sku));
            if (row.getOnHand() < qty) {
                throw new InsufficientStockException(
                        "Insufficient stock for " + sku + ": need " + qty + ", have " + row.getOnHand());
            }
        }
    }
}
