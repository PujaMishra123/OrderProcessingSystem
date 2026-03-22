package orderprocessing.config;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.repository.ProductEntityRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Import(ProductCatalogSeeder.class)
@Transactional
class ProductCatalogSeederTest {

    @Autowired
    private ProductEntityRepository products;

    @Autowired
    private ProductCatalogSeeder seeder;

    @Test
    void run_seedsRowsWhenTableIsEmpty() {
        products.deleteAll();

        seeder.run(new DefaultApplicationArguments(new String[] {}));

        assertThat(products.count()).isEqualTo(6);
    }

    @Test
    void run_isIdempotentWhenDataAlreadyExists() {
        products.deleteAll();
        seeder.run(new DefaultApplicationArguments(new String[] {}));
        long afterFirst = products.count();

        seeder.run(new DefaultApplicationArguments(new String[] {}));

        assertThat(products.count()).isEqualTo(afterFirst);
    }
}
