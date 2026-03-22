package orderprocessing.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import orderprocessing.config.JpaTestApplication;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.entity.OrderEntity;
import orderprocessing.entity.OrderLineEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Transactional
class OrderEntityRepositoryTest {

    @Autowired
    private OrderEntityRepository repository;

    @Test
    void findByStatus_returnsOrdersForThatStatus() {
        OrderEntity pending =
                new OrderEntity("o1", "c1", OrderStatus.PENDING, Instant.parse("2025-01-01T00:00:00Z"));
        pending.addLine(
                new OrderLineEntity("SKU-1", "A", 1.0, 1, ProductCategory.ELECTRONICS, 12));
        repository.save(pending);

        OrderEntity shipped =
                new OrderEntity("o2", "c1", OrderStatus.SHIPPED, Instant.parse("2025-01-02T00:00:00Z"));
        shipped.addLine(
                new OrderLineEntity("SKU-2", "B", 2.0, 1, ProductCategory.ELECTRONICS, 24));
        repository.save(shipped);

        assertThat(repository.findByStatus(OrderStatus.PENDING)).hasSize(1);
        assertThat(repository.findByStatus(OrderStatus.SHIPPED)).hasSize(1);
        assertThat(repository.findByStatus(OrderStatus.PENDING).get(0).getId()).isEqualTo("o1");
    }
}
