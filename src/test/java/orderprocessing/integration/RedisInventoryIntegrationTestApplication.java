package orderprocessing.integration;

import orderprocessing.checkout.CheckoutSessionRedisStore;
import orderprocessing.config.TransactionConfiguration;
import orderprocessing.domain.product.ProductFactory;
import orderprocessing.inventory.JpaInventoryTable;
import orderprocessing.redis.RedisLockService;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Minimal slice for Redis + JPA inventory/checkout integration tests. Uses explicit {@link Import}
 * so {@code orderprocessing.config} runners (seeders) are not picked up.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan(basePackages = "orderprocessing.entity")
@EnableJpaRepositories(basePackages = "orderprocessing.repository")
@Import({
    TransactionConfiguration.class,
    RedisLockService.class,
    ProductFactory.class,
    CheckoutSessionRedisStore.class,
    JpaInventoryTable.class
})
public class RedisInventoryIntegrationTestApplication {}
