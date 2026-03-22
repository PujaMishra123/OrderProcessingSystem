package orderprocessing.notification;

import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmailOrderNotificationObserverTest {

    @Test
    void onOrderPlaced_runsWithoutThrowing() {
        Order order =
                Order.reconstruct(
                        "o-1",
                        java.time.Instant.parse("2025-01-01T00:00:00Z"),
                        "customer-1",
                        List.of(new ElectronicsProduct("SKU", "Item", 2.5, 2)),
                        OrderStatus.PENDING);

        new EmailOrderNotificationObserver().onOrderPlaced(order);
    }
}
