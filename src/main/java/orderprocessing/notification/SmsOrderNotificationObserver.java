package orderprocessing.notification;

import orderprocessing.domain.order.Order;

public final class SmsOrderNotificationObserver implements OrderPlacedObserver {

    @Override
    public void onOrderPlaced(Order order) {
        System.out.println(
                "[notify:sms] Order "
                        + order.getId().substring(0, 8)
                        + "… placed. Status "
                        + order.getStatus()
                        + " (fake SMS)");
    }
}
