package orderprocessing.notification;

import orderprocessing.domain.order.Order;

public final class EmailOrderNotificationObserver implements OrderPlacedObserver {

    @Override
    public void onOrderPlaced(Order order) {
        System.out.println(
                "[notify:email] To customer "
                        + order.getCustomerId()
                        + ": Order "
                        + order.getId()
                        + " confirmed. Total "
                        + order.totalAmount()
                        + " (fake email)");
    }
}
