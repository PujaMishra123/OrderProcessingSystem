package orderprocessing.repository;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.config.JpaTestApplication;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.entity.ProductEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Transactional
class ProductEntityRepositoryTest {

    @Autowired
    private ProductEntityRepository repository;

    @Test
    void searchByTerm_matchesNameCaseInsensitive() {
        repository.save(
                new ProductEntity(
                        "SKU-100",
                        "Wireless mouse",
                        ProductCategory.ELECTRONICS,
                        "Ergonomic pointer",
                        19.99));

        assertThat(repository.searchByTerm("mouse")).extracting(ProductEntity::getSku).containsExactly("SKU-100");
        assertThat(repository.searchByTerm("MOUSE")).extracting(ProductEntity::getSku).containsExactly("SKU-100");
    }

    @Test
    void searchByTerm_matchesCategoryToken() {
        repository.save(
                new ProductEntity(
                        "SKU-501",
                        "Tee",
                        ProductCategory.CLOTHING,
                        "Cotton shirt",
                        12.0));

        assertThat(repository.searchByTerm("clothing")).extracting(ProductEntity::getSku).containsExactly("SKU-501");
    }
}
