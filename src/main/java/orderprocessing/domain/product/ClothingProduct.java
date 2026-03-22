package orderprocessing.domain.product;

public class ClothingProduct extends Product {

    public ClothingProduct(String sku, String name, double price, int quantity) {
        super(sku, name, price, quantity, ProductCategory.CLOTHING);
    }
}
