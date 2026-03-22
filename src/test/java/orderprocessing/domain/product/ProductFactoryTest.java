package orderprocessing.domain.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ProductFactoryTest {

    private final ProductFactory factory = new ProductFactory();

    @ParameterizedTest
    @EnumSource(
            value = ProductCategory.class,
            names = {"OTHER"},
            mode = EnumSource.Mode.EXCLUDE)
    void createProduct_supportedCategories(ProductCategory cat) {
        Product p = factory.createProduct(cat, "sku", "Name", 9.99, 2);
        assertThat(p.getCategory()).isEqualTo(cat);
        assertThat(p.getSku()).isEqualTo("sku");
        assertThat(p.lineTotal()).isEqualTo(9.99 * 2);
    }

    @Test
    void createProduct_otherCategory_throws() {
        assertThatThrownBy(() -> factory.createProduct(ProductCategory.OTHER, "s", "n", 1.0, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported");
    }
}
