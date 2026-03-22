package orderprocessing.domain.product;

public class FurnituresProduct extends Product {

    public FurnituresProduct(String sku, String name, double price, int quantity) {
        super(sku, name, price, quantity, ProductCategory.FURNITURE);
    }
}
