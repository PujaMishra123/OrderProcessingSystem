package orderprocessing.persistence;

import java.util.List;
import java.util.Optional;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderRepository;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.entity.OrderEntity;
import orderprocessing.repository.OrderEntityRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class JpaOrderRepository implements OrderRepository {

    private final OrderEntityRepository jpa;
    private final OrderEntityMapper mapper;

    public JpaOrderRepository(OrderEntityRepository jpa, OrderEntityMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Order save(Order order) {
        Optional<OrderEntity> existing = jpa.findWithLinesById(order.getId());
        if (existing.isEmpty()) {
            return mapper.toDomain(jpa.save(mapper.toNewEntity(order)));
        }
        OrderEntity e = existing.get();
        mapper.copyStatusOntoEntity(order, e);
        return mapper.toDomain(jpa.save(e));
    }

    @Override
    public Optional<Order> findById(String id) {
        return jpa.findWithLinesById(id).map(mapper::toDomain);
    }

    @Override
    public List<Order> findAll() {
        return jpa.findAllWithLines().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Order> findByStatus(OrderStatus status) {
        return jpa.findByStatus(status).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean deleteById(String id) {
        if (!jpa.existsById(id)) {
            return false;
        }
        jpa.deleteById(id);
        return true;
    }
}
