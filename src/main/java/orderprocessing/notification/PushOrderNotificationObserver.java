package orderprocessing.notification;

import orderprocessing.domain.order.Order;

public final class PushOrderNotificationObserver implements OrderPlacedObserver {

    @Override
    public void onOrderPlaced(Order order) {
        System.out.println(
                "[notify:push] App badge updated for user "
                        + order.getCustomerId()
                        + " — new order "
                        + order.getId()
                        + " (fake push)");
    }
}
