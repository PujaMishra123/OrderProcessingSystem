package orderprocessing.domain.order;

import java.util.List;
import orderprocessing.domain.product.Product;

public final class DefaultOrderFactory implements OrderFactory {

    @Override
    public Order createPendingOrder(String customerId, List<Product> products) {
        return Order.builder(customerId).addAllProducts(products).build();
    }
}
