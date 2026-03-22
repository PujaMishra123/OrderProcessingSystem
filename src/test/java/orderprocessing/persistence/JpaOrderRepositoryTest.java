package orderprocessing.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.config.JpaTestApplication;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderRepository;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.ProductFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Import({JpaOrderRepository.class, OrderEntityMapper.class, ProductFactory.class})
@Transactional
class JpaOrderRepositoryTest {

    @Autowired
    private OrderRepository orders;

    @Test
    void saveNew_findById_roundTrip() {
        Order created = Order.builder("c1").addProduct(new ElectronicsProduct("s", "n", 10.0, 2)).build();
        Order saved = orders.save(created);

        assertThat(orders.findById(saved.getId())).isPresent().get().satisfies(o -> {
            assertThat(o.getCustomerId()).isEqualTo("c1");
            assertThat(o.getProducts()).hasSize(1);
            assertThat(o.totalAmount()).isEqualTo(20.0);
        });
    }

    @Test
    void saveExisting_updatesStatus() {
        Order created = Order.builder("c").addProduct(new ElectronicsProduct("s", "n", 1.0, 1)).build();
        Order saved = orders.save(created);
        saved.setStatus(OrderStatus.PROCESSING);
        orders.save(saved);

        assertThat(orders.findById(saved.getId())).isPresent().get().extracting(Order::getStatus).isEqualTo(OrderStatus.PROCESSING);
    }

    @Test
    void findByStatus_filters() {
        Order a = Order.builder("c").addProduct(new ElectronicsProduct("s1", "n", 1.0, 1)).build();
        Order b = Order.builder("c").addProduct(new ElectronicsProduct("s2", "n", 1.0, 1)).build();
        orders.save(a);
        orders.save(b);
        b.setStatus(OrderStatus.SHIPPED);
        orders.save(b);

        assertThat(orders.findByStatus(OrderStatus.PENDING)).extracting(Order::getId).containsExactlyInAnyOrder(a.getId());
        assertThat(orders.findByStatus(OrderStatus.SHIPPED)).extracting(Order::getId).containsExactlyInAnyOrder(b.getId());
    }

    @Test
    void deleteById_removesOrder() {
        Order o = Order.builder("c").addProduct(new ElectronicsProduct("s", "n", 1.0, 1)).build();
        orders.save(o);
        assertThat(orders.deleteById(o.getId())).isTrue();
        assertThat(orders.findById(o.getId())).isEmpty();
    }
}
