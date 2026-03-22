package orderprocessing.repository;

import java.util.List;
import orderprocessing.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductEntityRepository extends JpaRepository<ProductEntity, String> {

    @Query(
            value =
                    "select * from product p where "
                            + "lower(p.sku) like lower(concat('%', :q, '%')) "
                            + "or lower(p.name) like lower(concat('%', :q, '%')) "
                            + "or lower(p.description) like lower(concat('%', :q, '%')) "
                            + "or lower(p.category) like lower(concat('%', :q, '%'))",
            nativeQuery = true)
    List<ProductEntity> searchByTerm(@Param("q") String q);
}
