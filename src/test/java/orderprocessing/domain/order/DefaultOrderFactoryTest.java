package orderprocessing.domain.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.Product;
import org.junit.jupiter.api.Test;

class DefaultOrderFactoryTest {

    private final DefaultOrderFactory factory = new DefaultOrderFactory();

    @Test
    void createPendingOrder_wrapsProductsInOrder() {
        List<Product> lines = new ArrayList<>();
        lines.add(new ElectronicsProduct("a", "A", 2.0, 3));
        Order order = factory.createPendingOrder("user-1", lines);

        assertThat(order.getCustomerId()).isEqualTo("user-1");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getProducts()).hasSize(1);
        assertThat(order.totalAmount()).isEqualTo(6.0);
    }
}
