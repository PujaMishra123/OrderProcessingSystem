package orderprocessing.config.redis;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.core.env.ConfigurableEnvironment;
import redis.embedded.RedisServer;

/**
 * If nothing is listening on the configured Redis host/port, starts an in-process embedded Redis
 * (no Docker required). Set {@code orderprocessing.redis.embedded-auto-start=false} to require an
 * external server instead.
 */
public final class EmbeddedRedisIfUnavailableInitializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(EmbeddedRedisIfUnavailableInitializer.class);

    private static volatile RedisServer embeddedServer;

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment env = context.getEnvironment();
        if (!env.getProperty("orderprocessing.redis.embedded-auto-start", Boolean.class, true)) {
            return;
        }
        String host = env.getProperty("spring.data.redis.host", "localhost");
        int port = env.getProperty("spring.data.redis.port", Integer.class, 6379);
        if (isRedisReachable(host, port, Duration.ofMillis(300))) {
            log.info("Using existing Redis at {}:{}.", host, port);
            return;
        }
        try {
            embeddedServer = RedisServer.builder().port(port).build();
            embeddedServer.start();
            log.warn(
                    "No Redis at {}:{} — started embedded Redis on that port. For production, run a real Redis"
                            + " (e.g. docker compose up -d) and set orderprocessing.redis.embedded-auto-start=false.",
                    host,
                    port);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Could not start embedded Redis on port "
                            + port
                            + ". Start Redis (e.g. `docker compose up -d` from the project root) or free the port.",
                    e);
        }
        context.addApplicationListener(
                (org.springframework.context.ApplicationListener<ContextClosedEvent>)
                        event -> stopEmbedded());
    }

    private static void stopEmbedded() {
        RedisServer server = embeddedServer;
        embeddedServer = null;
        if (server != null && server.isActive()) {
            try {
                server.stop();
            } catch (Exception e) {
                log.debug("Stopping embedded Redis: {}", e.getMessage());
            }
        }
    }

    private static boolean isRedisReachable(String host, int port, Duration timeout) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), (int) timeout.toMillis());
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
