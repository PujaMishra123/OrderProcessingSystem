package orderprocessing.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.config.JpaTestApplication;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.entity.ProductEntity;
import orderprocessing.repository.ProductEntityRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Import(ProductCatalogAccess.class)
@Transactional
class ProductCatalogAccessTest {

    @Autowired
    private ProductEntityRepository productRepository;

    @Autowired
    private ProductCatalogAccess catalogAccess;

    @Test
    void findMatching_nullOrBlank_returnsEmpty() {
        assertThat(catalogAccess.findMatching(null)).isEmpty();
        assertThat(catalogAccess.findMatching("")).isEmpty();
        assertThat(catalogAccess.findMatching("   ")).isEmpty();
    }

    @Test
    void findMatching_returnsCatalogProductsFromDatabase() {
        productRepository.save(
                new ProductEntity(
                        "SKU-200",
                        "USB cable",
                        ProductCategory.ELECTRONICS,
                        "USB-C 1m",
                        5.5));

        assertThat(catalogAccess.findMatching("usb"))
                .singleElement()
                .satisfies(
                        p -> {
                            assertThat(p.sku()).isEqualTo("SKU-200");
                            assertThat(p.name()).isEqualTo("USB cable");
                            assertThat(p.listPrice()).isEqualTo(5.5);
                        });
    }
}
