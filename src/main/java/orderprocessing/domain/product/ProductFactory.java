package orderprocessing.domain.product;

import org.springframework.stereotype.Component;

@Component
public class ProductFactory {

    public Product createProduct(
            ProductCategory category, String sku, String name, double price, int quantity) {
        switch (category) {
            case ELECTRONICS:
                return new ElectronicsProduct(sku, name, price, quantity);
            case CLOTHING:
                return new ClothingProduct(sku, name, price, quantity);
            case GROCERY:
                return new GroceryProduct(sku, name, price, quantity);
            case FURNITURE:
                return new FurnituresProduct(sku, name, price, quantity);
            case OTHER:
            default:
                throw new IllegalArgumentException("Unsupported product category: " + category);
        }
    }
}
