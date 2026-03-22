package orderprocessing.checkout;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.Product;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.domain.product.ProductFactory;
import orderprocessing.exception.CheckoutExpiredException;
import orderprocessing.inventory.InventoryTable;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Checkout session and reservation source of truth in Redis: session JSON (TTL), a durable pending
 * quantity map (for sweeper / expiry cleanup), expiry index (ZSET), and per-SKU reserved totals
 * (HASH) used by {@link orderprocessing.inventory.JpaInventoryTable#getReserved(String)}.
 */
@Component
public class CheckoutSessionRedisStore {

    static final String PREFIX = "checkout:session:";
    /** ZSET member = checkoutId, score = expiresAt epoch millis (sweeper uses this). */
    public static final String CHECKOUT_EXPIRY_ZSET = "checkout:expiry";
    /** HASH field = checkoutId, value = JSON map sku → qty (released on delete / commit / sweeper). */
    private static final String PENDING_HASH = "checkout:pending";
    /** HASH field = sku, value = total reserved units across active checkouts. */
    private static final String RESERVED_SKU_HASH = "inv:reserved:sku";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final ProductFactory productFactory;
    private final InventoryTable inventory;

    public CheckoutSessionRedisStore(
            StringRedisTemplate redis,
            ObjectMapper objectMapper,
            ProductFactory productFactory,
            @Lazy InventoryTable inventory) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.productFactory = productFactory;
        this.inventory = inventory;
    }

    public void save(String checkoutId, String customerId, Instant expiresAt, List<Product> lines) {
        long seconds = Duration.between(Instant.now(), expiresAt).toSeconds();
        if (seconds < 1) {
            seconds = 1;
        }
        CheckoutSessionPayload payload = toPayload(customerId, expiresAt, lines);
        try {
            Map<String, Integer> qtyBySku = mergeSkuQuantities(lines);
            String qtyJson = objectMapper.writeValueAsString(qtyBySku);
            redis.opsForHash().put(PENDING_HASH, checkoutId, qtyJson);
            redis.opsForZSet().add(CHECKOUT_EXPIRY_ZSET, checkoutId, expiresAt.toEpochMilli());
            for (Map.Entry<String, Integer> e : qtyBySku.entrySet()) {
                redis.opsForHash().increment(RESERVED_SKU_HASH, e.getKey(), e.getValue().longValue());
            }
            String json = objectMapper.writeValueAsString(payload);
            redis.opsForValue().set(PREFIX + checkoutId, json, Duration.ofSeconds(seconds));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize checkout session", e);
        }
    }

    public void delete(String checkoutId) {
        String pendingJson = (String) redis.opsForHash().get(PENDING_HASH, checkoutId);
        if (pendingJson != null) {
            Map<String, Integer> qty = parseSkuQtyJson(pendingJson);
            for (Map.Entry<String, Integer> e : qty.entrySet()) {
                decrementReservedSafely(e.getKey(), e.getValue());
            }
            redis.opsForHash().delete(PENDING_HASH, checkoutId);
        } else {
            String sessionJson = redis.opsForValue().get(PREFIX + checkoutId);
            if (sessionJson != null) {
                Map<String, Integer> fromSession = skuQtyFromSessionJson(sessionJson);
                for (Map.Entry<String, Integer> e : fromSession.entrySet()) {
                    decrementReservedSafely(e.getKey(), e.getValue());
                }
            }
        }
        redis.opsForZSet().remove(CHECKOUT_EXPIRY_ZSET, checkoutId);
        redis.delete(PREFIX + checkoutId);
    }

    public boolean hasSession(String checkoutId) {
        return Boolean.TRUE.equals(redis.hasKey(PREFIX + checkoutId));
    }

    /** True if this checkout id already has reservation ledger rows (duplicate guard). */
    public boolean reservationRecordExists(String checkoutId) {
        return Boolean.TRUE.equals(redis.opsForHash().hasKey(PENDING_HASH, checkoutId));
    }

    public int getReservedQuantityForSku(String sku) {
        Object v = redis.opsForHash().get(RESERVED_SKU_HASH, sku);
        if (v == null) {
            return 0;
        }
        try {
            return Integer.parseInt(v.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Quantities held for this checkout (pending hash first, else parsed session payload). Empty if
     * nothing is reserved.
     */
    public Map<String, Integer> getReservationQuantities(String checkoutId) {
        String pendingJson = (String) redis.opsForHash().get(PENDING_HASH, checkoutId);
        if (pendingJson != null) {
            return parseSkuQtyJson(pendingJson);
        }
        String sessionJson = redis.opsForValue().get(PREFIX + checkoutId);
        if (sessionJson != null) {
            return skuQtyFromSessionJson(sessionJson);
        }
        return Map.of();
    }

    public PendingCheckout requireActive(String checkoutId) {
        String key = PREFIX + checkoutId;
        String json = redis.opsForValue().get(key);
        if (json == null) {
            inventory.releaseCheckout(checkoutId);
            throw new CheckoutExpiredException("Checkout expired before payment");
        }
        CheckoutSessionPayload p;
        try {
            p = objectMapper.readValue(json, new TypeReference<CheckoutSessionPayload>() {});
        } catch (Exception e) {
            redis.delete(key);
            inventory.releaseCheckout(checkoutId);
            throw new CheckoutExpiredException("Checkout session invalid or corrupted in Redis");
        }
        Instant expiresAt = Instant.ofEpochMilli(p.expiresAtEpochMilli());
        if (Instant.now().isAfter(expiresAt)) {
            redis.delete(key);
            inventory.releaseCheckout(checkoutId);
            throw new CheckoutExpiredException("Checkout expired before payment");
        }
        return new PendingCheckout(p.customerId(), mapLines(p.lines()), expiresAt);
    }

    private static CheckoutSessionPayload toPayload(
            String customerId, Instant expiresAt, List<Product> lines) {
        List<CheckoutLinePayload> out = new ArrayList<>();
        for (Product p : lines) {
            Integer w = p instanceof ElectronicsProduct e ? e.getWarrantyMonths() : null;
            out.add(
                    new CheckoutLinePayload(
                            p.getSku(),
                            p.getName(),
                            p.getPrice(),
                            p.getQuantity(),
                            p.getCategory().name(),
                            w));
        }
        return new CheckoutSessionPayload(customerId, expiresAt.toEpochMilli(), out);
    }

    private List<Product> mapLines(List<CheckoutLinePayload> lines) {
        List<Product> products = new ArrayList<>();
        for (CheckoutLinePayload l : lines) {
            ProductCategory cat = ProductCategory.valueOf(l.category());
            Product p =
                    productFactory.createProduct(
                            cat, l.sku(), l.name(), l.price(), l.quantity());
            if (p instanceof ElectronicsProduct ep && l.warrantyMonths() != null) {
                ep.setWarrantyMonths(l.warrantyMonths());
            }
            products.add(p);
        }
        return products;
    }

    private static Map<String, Integer> mergeSkuQuantities(List<Product> lines) {
        Map<String, Integer> m = new HashMap<>();
        for (Product p : lines) {
            m.merge(p.getSku(), p.getQuantity(), Integer::sum);
        }
        return m;
    }

    private Map<String, Integer> parseSkuQtyJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Integer>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private Map<String, Integer> skuQtyFromSessionJson(String sessionJson) {
        try {
            CheckoutSessionPayload p =
                    objectMapper.readValue(sessionJson, new TypeReference<CheckoutSessionPayload>() {});
            Map<String, Integer> m = new HashMap<>();
            for (CheckoutLinePayload l : p.lines()) {
                m.merge(l.sku(), l.quantity(), Integer::sum);
            }
            return m;
        } catch (Exception e) {
            return Map.of();
        }
    }

    private void decrementReservedSafely(String sku, int qty) {
        Long after = redis.opsForHash().increment(RESERVED_SKU_HASH, sku, -qty);
        if (after != null && after <= 0) {
            redis.opsForHash().delete(RESERVED_SKU_HASH, sku);
        }
    }
}
