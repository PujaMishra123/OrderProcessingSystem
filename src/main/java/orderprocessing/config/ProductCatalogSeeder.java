package orderprocessing.config;

import java.util.List;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.entity.ProductEntity;
import orderprocessing.repository.ProductEntityRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class ProductCatalogSeeder implements ApplicationRunner {

    private final ProductEntityRepository products;

    public ProductCatalogSeeder(ProductEntityRepository products) {
        this.products = products;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (products.count() > 0) {
            return;
        }
        products.saveAll(
                List.of(
                        new ProductEntity(
                                "SKU-100",
                                "Wireless mouse",
                                ProductCategory.ELECTRONICS,
                                "Ergonomic wireless mouse with long battery life",
                                19.99),
                        new ProductEntity(
                                "SKU-200",
                                "USB cable",
                                ProductCategory.ELECTRONICS,
                                "USB-C charging and data cable 1m",
                                5.50),
                        new ProductEntity(
                                "SKU-300",
                                "Mechanical keyboard",
                                ProductCategory.ELECTRONICS,
                                "RGB mechanical keyboard for gaming and typing",
                                10.00),
                        new ProductEntity(
                                "SKU-400",
                                "27-inch monitor",
                                ProductCategory.ELECTRONICS,
                                "4K HDR display for work and entertainment",
                                99.00),
                        new ProductEntity(
                                "SKU-501",
                                "Cotton t-shirt",
                                ProductCategory.CLOTHING,
                                "Basic crew neck tee assorted colors",
                                14.99),
                        new ProductEntity(
                                "SKU-601",
                                "Office desk",
                                ProductCategory.FURNITURE,
                                "Adjustable height standing desk",
                                249.00)));
    }
}
