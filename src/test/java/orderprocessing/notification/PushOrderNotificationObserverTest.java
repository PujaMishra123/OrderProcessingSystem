package orderprocessing.notification;

import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import java.util.List;
import org.junit.jupiter.api.Test;

class PushOrderNotificationObserverTest {

    @Test
    void onOrderPlaced_runsWithoutThrowing() {
        Order order =
                Order.reconstruct(
                        "order-id-1",
                        java.time.Instant.now(),
                        "user-42",
                        List.of(new ElectronicsProduct("s", "n", 1.0, 1)),
                        OrderStatus.PENDING);

        new PushOrderNotificationObserver().onOrderPlaced(order);
    }
}
