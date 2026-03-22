package orderprocessing.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RedisLockServiceTest {

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> valueOps;

    @Test
    void runWithLock_runsActionAndDeletesKeyWhenAcquired() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(eq("lock:k"), eq("1"), any(Duration.class))).thenReturn(true);

        RedisLockService svc = new RedisLockService(redis, "lock:k", 30);
        AtomicInteger counter = new AtomicInteger();
        svc.runWithLock("lock:k", Duration.ofSeconds(5), counter::incrementAndGet);

        assertThat(counter.get()).isEqualTo(1);
        verify(redis).delete("lock:k");
    }

    @Test
    void runWithLock_whenKeyNotAcquired_throws() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(eq("lock:k"), eq("1"), any(Duration.class))).thenReturn(false);

        RedisLockService svc = new RedisLockService(redis, "lock:k", 30);

        assertThatThrownBy(() -> svc.runWithLock("lock:k", Duration.ofSeconds(1), () -> {}))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Could not acquire Redis lock");
    }
}
