package orderprocessing.domain.product;

public class GroceryProduct extends Product {

    public GroceryProduct(String sku, String name, double price, int quantity) {
        super(sku, name, price, quantity, ProductCategory.GROCERY);
    }
}
