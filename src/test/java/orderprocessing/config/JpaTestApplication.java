package orderprocessing.config;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Minimal Spring context for JPA integration tests: entities + repositories only (no Redis,
 * scheduling, or facade beans).
 */
@SpringBootConfiguration
@EnableAutoConfiguration(
        exclude = {RedisAutoConfiguration.class, RedisRepositoriesAutoConfiguration.class})
@EntityScan(basePackages = "orderprocessing.entity")
@EnableJpaRepositories(basePackages = "orderprocessing.repository")
public class JpaTestApplication {}
