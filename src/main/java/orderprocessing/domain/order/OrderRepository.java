package orderprocessing.domain.order;

import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(String id);

    List<Order> findAll();

    List<Order> findByStatus(OrderStatus status);

    boolean deleteById(String id);
}
