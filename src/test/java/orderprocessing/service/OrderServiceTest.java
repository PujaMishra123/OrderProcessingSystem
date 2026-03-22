package orderprocessing.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import orderprocessing.domain.order.DefaultOrderFactory;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderRepository;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.exception.InsufficientStockException;
import orderprocessing.exception.PaymentFailedException;
import orderprocessing.inventory.InventoryTable;
import orderprocessing.notification.OrderNotificationPublisher;
import orderprocessing.payment.CardPaymentStrategy;
import orderprocessing.payment.PaymentResult;
import orderprocessing.payment.PaymentStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository repository;

    @Mock
    private InventoryTable inventory;

    @Mock
    private OrderNotificationPublisher notifications;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(repository, new DefaultOrderFactory(), inventory, notifications);
    }

    @Test
    void createOrder_onPaymentFailure_doesNotPersist() {
        PaymentStrategy bad = r -> PaymentResult.declined("no funds");
        assertThatThrownBy(
                        () ->
                                orderService.createOrder(
                                        "c1", List.of(new ElectronicsProduct("s", "n", 1.0, 1)), bad))
                .isInstanceOf(PaymentFailedException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void createOrder_commitsInventoryAndNotifies() {
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order out =
                orderService.createOrder(
                        "c1", List.of(new ElectronicsProduct("s", "n", 2.0, 2)), new CardPaymentStrategy());

        assertThat(out.getCustomerId()).isEqualTo("c1");
        verify(inventory).commitDeductionForPlacedOrder(out.getProducts());
        verify(notifications).notifyOrderPlaced(out);
    }

    @Test
    void createOrder_rollsBackOrderWhenInventoryFails() {
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new InsufficientStockException("x"))
                .when(inventory)
                .commitDeductionForPlacedOrder(any());

        assertThatThrownBy(
                        () ->
                                orderService.createOrder(
                                        "c1", List.of(new ElectronicsProduct("s", "n", 1.0, 1)), new CardPaymentStrategy()))
                .isInstanceOf(InsufficientStockException.class);

        ArgumentCaptor<String> idCaptor = ArgumentCaptor.forClass(String.class);
        verify(repository).deleteById(idCaptor.capture());
        verify(notifications, never()).notifyOrderPlaced(any());
    }

    @Test
    void placeOrderAfterPaidCheckout_commitsReservation() {
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        Order out =
                orderService.placeOrderAfterPaidCheckout(
                        "c1", List.of(new ElectronicsProduct("s", "n", 1.0, 1)), "chk-1");

        verify(inventory).commitReservedPlacedOrder(eq("chk-1"), eq(out.getProducts()));
        verify(notifications).notifyOrderPlaced(out);
    }

    @Test
    void cancelOrder_pending_restoresInventoryAndDeletes() {
        Order pending = Order.builder("c").addProduct(new ElectronicsProduct("s", "n", 1.0, 1)).build();
        when(repository.findById(pending.getId())).thenReturn(Optional.of(pending));

        orderService.cancelOrder(pending.getId());

        verify(inventory).restoreForCancelledOrder(pending.getProducts());
        verify(repository).deleteById(pending.getId());
    }

    @Test
    void cancelOrder_nonPending_throws() {
        Order shipped = Order.builder("c").addProduct(new ElectronicsProduct("s", "n", 1.0, 1)).build();
        shipped.setStatus(OrderStatus.SHIPPED);
        when(repository.findById(shipped.getId())).thenReturn(Optional.of(shipped));

        assertThatThrownBy(() -> orderService.cancelOrder(shipped.getId()))
                .isInstanceOf(IllegalStateException.class);
        verify(inventory, never()).restoreForCancelledOrder(any());
    }

    @Test
    void promotePendingToProcessing_updatesEachPending() {
        Order p1 = Order.builder("a").addProduct(new ElectronicsProduct("s1", "n", 1.0, 1)).build();
        Order p2 = Order.builder("b").addProduct(new ElectronicsProduct("s2", "n", 1.0, 1)).build();
        when(repository.findAll()).thenReturn(List.of(p1, p2));

        int n = orderService.promotePendingToProcessing();

        assertThat(n).isEqualTo(2);
        verify(repository, org.mockito.Mockito.times(2)).save(any(Order.class));
        assertThat(p1.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(p2.getStatus()).isEqualTo(OrderStatus.PROCESSING);
    }
}
