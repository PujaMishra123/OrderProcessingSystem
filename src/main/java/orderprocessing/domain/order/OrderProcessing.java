package orderprocessing.domain.order;

import java.util.List;
import orderprocessing.domain.product.Product;
import orderprocessing.payment.PaymentStrategy;

public interface OrderProcessing {

    Order createOrder(String customerId, List<Product> products, PaymentStrategy payment);

    Order placeOrderAfterPaidCheckout(
            String customerId, List<Product> products, String checkoutReservationId);

    Order submitOrder(Order order, PaymentStrategy payment, String checkoutReservationId);

    Order getOrder(String orderId);

    Order updateStatus(String orderId, OrderStatus newStatus);

    List<Order> listAllOrders();

    List<Order> listOrdersByStatus(OrderStatus status);

    void cancelOrder(String orderId);

    int promotePendingToProcessing();
}
