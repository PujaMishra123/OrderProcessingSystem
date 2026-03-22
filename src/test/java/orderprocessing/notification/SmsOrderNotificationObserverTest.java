package orderprocessing.notification;

import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import java.util.List;
import org.junit.jupiter.api.Test;

class SmsOrderNotificationObserverTest {

    @Test
    void onOrderPlaced_runsWithoutThrowing() {
        Order order =
                Order.reconstruct(
                        "12345678-abcd",
                        java.time.Instant.now(),
                        "c1",
                        List.of(new ElectronicsProduct("s", "n", 1.0, 1)),
                        OrderStatus.PENDING);

        new SmsOrderNotificationObserver().onOrderPlaced(order);
    }
}
