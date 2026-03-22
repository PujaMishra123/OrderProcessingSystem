package orderprocessing.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import orderprocessing.checkout.CheckoutSessionRedisStore;
import orderprocessing.checkout.PendingCheckout;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.Product;
import orderprocessing.exception.InsufficientStockException;
import orderprocessing.inventory.InventoryTable;
import orderprocessing.repository.InventorySkuEntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * End-to-end inventory + checkout reservation using real Redis (Testcontainers) and H2 JPA.
 * Skips automatically when Docker is unavailable ({@code disabledWithoutDocker}).
 */
@SpringBootTest(classes = RedisInventoryIntegrationTestApplication.class)
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class JpaInventoryTableRedisIntegrationTest {

    private static final String TEST_SKU = "SKU-INT-TEST";

    @Container
    @ServiceConnection
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine")).withExposedPorts(6379);

    @DynamicPropertySource
    static void registerNonConnectionProps(DynamicPropertyRegistry registry) {
        registry.add("orderprocessing.redis.embedded-auto-start", () -> "false");
        registry.add("inventory.redis-lock-key", () -> "lock:inventory-it");
        registry.add("inventory.redis-lock-ttl-seconds", () -> "30");
    }

    @Autowired
    private InventoryTable inventory;

    @Autowired
    private CheckoutSessionRedisStore checkoutSessions;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private InventorySkuEntityRepository skuRepository;

    @BeforeEach
    void resetRedisAndDb() {
        redis.execute(
                (RedisCallback<Object>)
                        connection -> {
                            connection.serverCommands().flushDb();
                            return null;
                        });
        skuRepository.deleteAll();
        inventory.setQuantity(TEST_SKU, 50);
    }

    @Test
    void reserveCheckout_updatesReservedTotalsInRedis() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct(TEST_SKU, "Item", 10.0, 3));

        inventory.reserveCheckout(
                "chk-1", "cust-1", Instant.now().plus(1, ChronoUnit.HOURS), lines);

        assertThat(inventory.getReserved(TEST_SKU)).isEqualTo(3);
        assertThat(inventory.getAvailable(TEST_SKU)).isEqualTo(47);
        assertThat(checkoutSessions.hasSession("chk-1")).isTrue();
        assertThat(checkoutSessions.reservationRecordExists("chk-1")).isTrue();
    }

    @Test
    void releaseCheckout_clearsRedisLedgerAndSession() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct(TEST_SKU, "Item", 10.0, 2));
        inventory.reserveCheckout(
                "chk-rel", "c", Instant.now().plus(1, ChronoUnit.HOURS), lines);

        inventory.releaseCheckout("chk-rel");

        assertThat(inventory.getReserved(TEST_SKU)).isZero();
        assertThat(checkoutSessions.hasSession("chk-rel")).isFalse();
    }

    @Test
    void commitReservedPlacedOrder_deductsOnHandAndClearsCheckout() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct(TEST_SKU, "Item", 10.0, 4));
        inventory.reserveCheckout(
                "chk-commit", "c", Instant.now().plus(1, ChronoUnit.HOURS), lines);

        inventory.commitReservedPlacedOrder("chk-commit", lines);

        assertThat(inventory.getOnHand(TEST_SKU)).isEqualTo(46);
        assertThat(inventory.getReserved(TEST_SKU)).isZero();
        assertThat(checkoutSessions.hasSession("chk-commit")).isFalse();
    }

    @Test
    void reserveCheckout_whenInsufficientStock_throws() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct(TEST_SKU, "Item", 10.0, 60));

        assertThatThrownBy(
                        () ->
                                inventory.reserveCheckout(
                                        "chk-x", "c", Instant.now().plus(1, ChronoUnit.HOURS), lines))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void reserveCheckout_duplicateId_throws() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct(TEST_SKU, "Item", 1.0, 1));
        Instant exp = Instant.now().plus(1, ChronoUnit.HOURS);
        inventory.reserveCheckout("dup", "c", exp, lines);

        assertThatThrownBy(() -> inventory.reserveCheckout("dup", "c", exp, lines))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already reserved");
    }

    @Test
    void requireActive_returnsCheckoutAfterReserve() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct(TEST_SKU, "Item", 5.0, 1));
        inventory.reserveCheckout(
                "chk-active", "customer-x", Instant.now().plus(30, ChronoUnit.MINUTES), lines);

        PendingCheckout pending = checkoutSessions.requireActive("chk-active");

        assertThat(pending.customerId()).isEqualTo("customer-x");
        assertThat(pending.lines()).hasSize(1);
        assertThat(pending.lines().get(0).getSku()).isEqualTo(TEST_SKU);
    }
}
