package orderprocessing.repository;

import java.util.List;
import java.util.Optional;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.entity.OrderEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderEntityRepository extends JpaRepository<OrderEntity, String> {

    @EntityGraph(attributePaths = "lines")
    @Query("select o from OrderEntity o where o.id = :id")
    Optional<OrderEntity> findWithLinesById(@Param("id") String id);

    @EntityGraph(attributePaths = "lines")
    @Query("select o from OrderEntity o")
    List<OrderEntity> findAllWithLines();

    @EntityGraph(attributePaths = "lines")
    List<OrderEntity> findByStatus(OrderStatus status);
}
