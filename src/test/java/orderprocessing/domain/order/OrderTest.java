package orderprocessing.domain.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.ProductCategory;
import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void builder_buildsPendingOrderWithProducts() {
        Order order =
                Order.builder("cust-1")
                        .addProduct(new ElectronicsProduct("SKU-1", "Mouse", 10.0, 2))
                        .build();

        assertThat(order.getCustomerId()).isEqualTo("cust-1");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getProducts()).hasSize(1);
        assertThat(order.totalAmount()).isEqualTo(20.0);
    }

    @Test
    void builder_requiresAtLeastOneLine() {
        assertThatThrownBy(() -> Order.builder("c").build()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reconstruct_preservesFields() {
        Instant t = Instant.parse("2024-06-01T12:00:00Z");
        var line = new ElectronicsProduct("s", "n", 5.0, 1);
        Order o = Order.reconstruct("oid", t, "c", List.of(line), OrderStatus.SHIPPED);

        assertThat(o.getId()).isEqualTo("oid");
        assertThat(o.getCreatedAt()).isEqualTo(t);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(o.totalAmount()).isEqualTo(5.0);
    }

    @Test
    void setStatus_updatesStatus() {
        Order order = Order.builder("c").addProduct(new ElectronicsProduct("s", "n", 1.0, 1)).build();
        order.setStatus(OrderStatus.PROCESSING);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PROCESSING);
    }
}
