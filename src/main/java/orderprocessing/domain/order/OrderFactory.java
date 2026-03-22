package orderprocessing.domain.order;

import java.util.List;
import orderprocessing.domain.product.Product;

public interface OrderFactory {

    Order createPendingOrder(String customerId, List<Product> products);
}
