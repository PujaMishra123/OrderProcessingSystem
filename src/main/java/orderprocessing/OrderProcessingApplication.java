package orderprocessing;

import orderprocessing.config.redis.EmbeddedRedisIfUnavailableInitializer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableJpaRepositories(basePackages = "orderprocessing.repository")
@EnableScheduling
public class OrderProcessingApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(OrderProcessingApplication.class);
        application.addInitializers(new EmbeddedRedisIfUnavailableInitializer());
        application.run(args);
    }
}
