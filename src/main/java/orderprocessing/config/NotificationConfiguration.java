package orderprocessing.config;

import orderprocessing.notification.EmailOrderNotificationObserver;
import orderprocessing.notification.OrderNotificationPublisher;
import orderprocessing.notification.PushOrderNotificationObserver;
import orderprocessing.notification.SmsOrderNotificationObserver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationConfiguration {

    @Bean
    OrderNotificationPublisher orderNotificationPublisher() {
        OrderNotificationPublisher publisher = new OrderNotificationPublisher();
        publisher.subscribe(new EmailOrderNotificationObserver());
        publisher.subscribe(new SmsOrderNotificationObserver());
        publisher.subscribe(new PushOrderNotificationObserver());
        return publisher;
    }
}
