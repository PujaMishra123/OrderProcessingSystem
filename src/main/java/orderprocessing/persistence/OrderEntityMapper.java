package orderprocessing.persistence;

import java.util.ArrayList;
import java.util.List;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.Product;
import orderprocessing.domain.product.ProductFactory;
import orderprocessing.entity.OrderEntity;
import orderprocessing.entity.OrderLineEntity;
import org.springframework.stereotype.Component;

@Component
public class OrderEntityMapper {

    private final ProductFactory productFactory;

    public OrderEntityMapper(ProductFactory productFactory) {
        this.productFactory = productFactory;
    }

    public OrderEntity toNewEntity(Order order) {
        OrderEntity e = new OrderEntity(order.getId(), order.getCustomerId(), order.getStatus(), order.getCreatedAt());
        for (Product p : order.getProducts()) {
            Integer warranty = p instanceof ElectronicsProduct ep ? ep.getWarrantyMonths() : null;
            OrderLineEntity line =
                    new OrderLineEntity(
                            p.getSku(), p.getName(), p.getPrice(), p.getQuantity(), p.getCategory(), warranty);
            e.addLine(line);
        }
        return e;
    }

    public Order toDomain(OrderEntity e) {
        List<Product> products = new ArrayList<>();
        for (OrderLineEntity line : e.getLines()) {
            Product p =
                    productFactory.createProduct(
                            line.getCategory(), line.getSku(), line.getName(), line.getPrice(), line.getQuantity());
            if (p instanceof ElectronicsProduct ep && line.getWarrantyMonths() != null) {
                ep.setWarrantyMonths(line.getWarrantyMonths());
            }
            products.add(p);
        }
        return Order.reconstruct(e.getId(), e.getCreatedAt(), e.getCustomerId(), products, e.getStatus());
    }

    public void copyStatusOntoEntity(Order domain, OrderEntity entity) {
        entity.setStatus(domain.getStatus());
    }
}
