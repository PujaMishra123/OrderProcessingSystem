package orderprocessing.notification;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import orderprocessing.domain.order.Order;

/** Subject: dispatches order-placed events to all subscribers. */
public final class OrderNotificationPublisher {

    private final List<OrderPlacedObserver> observers = new CopyOnWriteArrayList<>();

    public void subscribe(OrderPlacedObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    public void notifyOrderPlaced(Order order) {
        for (OrderPlacedObserver observer : observers) {
            observer.onOrderPlaced(order);
        }
    }
}
