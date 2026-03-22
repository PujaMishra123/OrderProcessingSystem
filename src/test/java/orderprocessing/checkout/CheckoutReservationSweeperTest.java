package orderprocessing.checkout;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Set;
import orderprocessing.inventory.InventoryTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

@ExtendWith(MockitoExtension.class)
class CheckoutReservationSweeperTest {

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ZSetOperations<String, String> zsetOps;

    @Mock
    private InventoryTable inventory;

    @InjectMocks
    private CheckoutReservationSweeper sweeper;

    @Test
    void deleteExpiredSessions_releasesEachCheckoutIdFromZSet() {
        when(redis.opsForZSet()).thenReturn(zsetOps);
        when(zsetOps.rangeByScore(
                        eq(CheckoutSessionRedisStore.CHECKOUT_EXPIRY_ZSET),
                        eq(Double.NEGATIVE_INFINITY),
                        anyDouble()))
                .thenReturn(Set.of("chk-a", "chk-b"));

        sweeper.deleteExpiredSessions();

        verify(inventory).releaseCheckout("chk-a");
        verify(inventory).releaseCheckout("chk-b");
    }
}
