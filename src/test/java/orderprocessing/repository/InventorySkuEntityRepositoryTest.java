package orderprocessing.repository;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.config.JpaTestApplication;
import orderprocessing.entity.InventorySkuEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Transactional
class InventorySkuEntityRepositoryTest {

    @Autowired
    private InventorySkuEntityRepository repository;

    @Test
    void saveAndFindById() {
        repository.save(new InventorySkuEntity("SKU-T", 42));

        assertThat(repository.findById("SKU-T")).isPresent().get().satisfies(e -> {
            assertThat(e.getSku()).isEqualTo("SKU-T");
            assertThat(e.getOnHand()).isEqualTo(42);
        });
    }
}
