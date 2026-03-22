package orderprocessing.notification;

import orderprocessing.domain.order.Order;

/** Observer notified when an order is successfully persisted (Observer pattern). */
public interface OrderPlacedObserver {

    void onOrderPlaced(Order order);
}
