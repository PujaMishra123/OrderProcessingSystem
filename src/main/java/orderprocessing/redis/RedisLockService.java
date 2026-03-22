package orderprocessing.redis;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisLockService {

    private final StringRedisTemplate redis;
    private final String inventoryLockKey;
    private final Duration inventoryLockTtl;

    public RedisLockService(
            StringRedisTemplate redis,
            @Value("${inventory.redis-lock-key}") String inventoryLockKey,
            @Value("${inventory.redis-lock-ttl-seconds}") int ttlSeconds) {
        this.redis = redis;
        this.inventoryLockKey = inventoryLockKey;
        this.inventoryLockTtl = Duration.ofSeconds(ttlSeconds);
    }

    public void runWithLock(String lockKey, Duration lockTtl, Runnable action) {
        Boolean acquired = redis.opsForValue().setIfAbsent(lockKey, "1", lockTtl);
        if (!Boolean.TRUE.equals(acquired)) {
            throw new IllegalStateException("Could not acquire Redis lock: " + lockKey);
        }
        try {
            action.run();
        } finally {
            redis.delete(lockKey);
        }
    }

    public void runWithInventoryLock(Runnable action) {
        runWithLock(inventoryLockKey, inventoryLockTtl, action);
    }
}
