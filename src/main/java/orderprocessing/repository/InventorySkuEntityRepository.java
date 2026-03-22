package orderprocessing.repository;

import orderprocessing.entity.InventorySkuEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventorySkuEntityRepository extends JpaRepository<InventorySkuEntity, String> {}
