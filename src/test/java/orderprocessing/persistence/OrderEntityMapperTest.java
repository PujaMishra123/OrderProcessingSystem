package orderprocessing.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.ProductFactory;
import orderprocessing.entity.OrderEntity;
import orderprocessing.entity.OrderLineEntity;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderEntityMapperTest {

    private final OrderEntityMapper mapper = new OrderEntityMapper(new ProductFactory());

    @Test
    void toNewEntity_and_toDomain_roundTrip() {
        ElectronicsProduct line = new ElectronicsProduct("SKU-1", "Kbd", 50.0, 1);
        line.setWarrantyMonths(36);
        Order original =
                Order.reconstruct(
                        "ord-1",
                        Instant.parse("2025-03-01T10:00:00Z"),
                        "cust",
                        List.of(line),
                        OrderStatus.PENDING);

        OrderEntity entity = mapper.toNewEntity(original);
        assertThat(entity.getLines()).hasSize(1);
        assertThat(entity.getLines().get(0).getWarrantyMonths()).isEqualTo(36);

        Order back = mapper.toDomain(entity);
        assertThat(back.getId()).isEqualTo("ord-1");
        assertThat(back.getProducts()).hasSize(1);
        assertThat(back.getProducts().get(0)).isInstanceOf(ElectronicsProduct.class);
        assertThat(((ElectronicsProduct) back.getProducts().get(0)).getWarrantyMonths()).isEqualTo(36);
    }

    @Test
    void copyStatusOntoEntity_updatesStatus() {
        OrderEntity entity =
                new OrderEntity("o", "c", OrderStatus.PENDING, Instant.now());
        entity.addLine(new OrderLineEntity("s", "n", 1.0, 1, orderprocessing.domain.product.ProductCategory.ELECTRONICS, null));
        Order domain =
                Order.reconstruct(
                        "o",
                        entity.getCreatedAt(),
                        "c",
                        List.of(new ElectronicsProduct("s", "n", 1.0, 1)),
                        OrderStatus.SHIPPED);

        mapper.copyStatusOntoEntity(domain, entity);

        assertThat(entity.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }
}
