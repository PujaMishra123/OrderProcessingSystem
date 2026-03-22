package orderprocessing.checkout;

import java.time.Instant;
import java.util.Set;
import orderprocessing.inventory.InventoryTable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Releases inventory for checkouts whose {@link CheckoutSessionRedisStore#CHECKOUT_EXPIRY_ZSET} score
 * is at or before now (session key may already have TTL-expired).
 */
@Component
public class CheckoutReservationSweeper {

    private final StringRedisTemplate redis;
    private final InventoryTable inventory;

    public CheckoutReservationSweeper(StringRedisTemplate redis, InventoryTable inventory) {
        this.redis = redis;
        this.inventory = inventory;
    }

    @Scheduled(fixedDelayString = "${checkout.sweeper-ms:60000}")
    public void deleteExpiredSessions() {
        long now = Instant.now().toEpochMilli();
        Set<String> ids =
                redis.opsForZSet()
                        .rangeByScore(
                                CheckoutSessionRedisStore.CHECKOUT_EXPIRY_ZSET,
                                Double.NEGATIVE_INFINITY,
                                (double) now);
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (String id : ids) {
            inventory.releaseCheckout(id);
        }
    }
}
