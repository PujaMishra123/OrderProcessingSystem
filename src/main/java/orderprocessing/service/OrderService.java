package orderprocessing.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import orderprocessing.domain.order.DefaultOrderFactory;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderFactory;
import orderprocessing.domain.order.OrderProcessing;
import orderprocessing.domain.order.OrderRepository;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.Product;
import orderprocessing.exception.InsufficientStockException;
import orderprocessing.exception.PaymentFailedException;
import orderprocessing.inventory.InventoryTable;
import orderprocessing.notification.OrderNotificationPublisher;
import orderprocessing.payment.PaymentRequest;
import orderprocessing.payment.PaymentResult;
import orderprocessing.payment.PaymentStrategy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService implements OrderProcessing {

    private final OrderRepository repository;
    private final OrderFactory orderFactory;
    private final InventoryTable inventory;
    private final OrderNotificationPublisher orderNotifications;

    @Autowired
    public OrderService(
            OrderRepository repository,
            InventoryTable inventory,
            OrderNotificationPublisher orderNotifications) {
        this(repository, new DefaultOrderFactory(), inventory, orderNotifications);
    }

    /** For tests that supply a custom {@link OrderFactory}. */
    OrderService(
            OrderRepository repository,
            OrderFactory orderFactory,
            InventoryTable inventory,
            OrderNotificationPublisher orderNotifications) {
        this.repository = repository;
        this.orderFactory = orderFactory;
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.orderNotifications = Objects.requireNonNull(orderNotifications, "orderNotifications");
    }

    @Override
    public Order createOrder(String customerId, List<Product> products, PaymentStrategy payment) {
        double total = totalLineAmount(products);
        requireSuccessfulPayment(
                payment, PaymentRequest.forDirectCartCheckout(customerId, total, products.size()));
        return persistWithoutReservation(orderFactory.createPendingOrder(customerId, products));
    }

    @Override
    public Order placeOrderAfterPaidCheckout(
            String customerId, List<Product> products, String checkoutReservationId) {
        Objects.requireNonNull(checkoutReservationId, "checkoutReservationId");
        return persistWithReservation(
                checkoutReservationId, orderFactory.createPendingOrder(customerId, products));
    }

    @Override
    public Order submitOrder(Order order, PaymentStrategy payment, String checkoutReservationId) {
        if (checkoutReservationId != null) {
            return persistWithReservation(checkoutReservationId, order);
        }
        requireSuccessfulPayment(
                payment,
                PaymentRequest.forSubmitOrder(
                        order.getCustomerId(), order.totalAmount(), order.getId()));
        return persistWithoutReservation(order);
    }

    private static double totalLineAmount(List<Product> products) {
        return products.stream().mapToDouble(Product::lineTotal).sum();
    }

    private static void requireSuccessfulPayment(PaymentStrategy payment, PaymentRequest request) {
        Objects.requireNonNull(payment, "payment");
        PaymentResult result = payment.authorize(request);
        if (!result.success()) {
            throw new PaymentFailedException(result.message());
        }
    }

    private Order persistWithoutReservation(Order order) {
        Order saved = repository.save(order);
        try {
            inventory.commitDeductionForPlacedOrder(saved.getProducts());
        } catch (InsufficientStockException e) {
            repository.deleteById(saved.getId());
            throw e;
        }
        orderNotifications.notifyOrderPlaced(saved);
        return saved;
    }

    private Order persistWithReservation(String checkoutReservationId, Order order) {
        Order saved = repository.save(order);
        try {
            inventory.commitReservedPlacedOrder(checkoutReservationId, saved.getProducts());
        } catch (RuntimeException e) {
            repository.deleteById(saved.getId());
            throw e;
        }
        orderNotifications.notifyOrderPlaced(saved);
        return saved;
    }

    @Override
    public Order getOrder(String orderId) {
        return repository.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("Order not found: " + orderId));
    }

    @Override
    public Order updateStatus(String orderId, OrderStatus newStatus) {
        Order order = getOrder(orderId);
        order.setStatus(newStatus);
        return repository.save(order);
    }

    @Override
    public List<Order> listAllOrders() {
        return repository.findAll();
    }

    @Override
    public List<Order> listOrdersByStatus(OrderStatus status) {
        return repository.findByStatus(status);
    }

    @Override
    public void cancelOrder(String orderId) {
        Order order = getOrder(orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING orders can be cancelled; current status is " + order.getStatus());
        }
        inventory.restoreForCancelledOrder(order.getProducts());
        repository.deleteById(orderId);
    }

    @Override
    public int promotePendingToProcessing() {
        int count = 0;
        for (Order order : repository.findAll()) {
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.PROCESSING);
                repository.save(order);
                count++;
            }
        }
        return count;
    }
}
