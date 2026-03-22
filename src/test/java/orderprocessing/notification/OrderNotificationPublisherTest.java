package orderprocessing.notification;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderNotificationPublisherTest {

    @Test
    void notifyOrderPlaced_invokesAllObservers() {
        OrderPlacedObserver a = mock(OrderPlacedObserver.class);
        OrderPlacedObserver b = mock(OrderPlacedObserver.class);
        OrderNotificationPublisher publisher = new OrderNotificationPublisher();
        publisher.subscribe(a);
        publisher.subscribe(b);

        Order order =
                orderprocessing.domain.order.Order.reconstruct(
                        "o1",
                        java.time.Instant.now(),
                        "c1",
                        List.of(new ElectronicsProduct("s", "n", 1.0, 1)),
                        OrderStatus.PENDING);

        publisher.notifyOrderPlaced(order);

        verify(a).onOrderPlaced(order);
        verify(b).onOrderPlaced(order);
    }

    @Test
    void subscribe_ignoresNull() {
        OrderNotificationPublisher publisher = new OrderNotificationPublisher();
        publisher.subscribe(null);
        publisher.notifyOrderPlaced(
                Order.builder("c")
                        .addProduct(new ElectronicsProduct("s", "n", 1.0, 1))
                        .build());
        // no exception
    }
}
