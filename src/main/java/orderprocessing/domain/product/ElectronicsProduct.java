package orderprocessing.domain.product;

public class ElectronicsProduct extends Product {

    private int warrantyMonths;

    public ElectronicsProduct(String sku, String name, double price, int quantity) {
        super(sku, name, price, quantity, ProductCategory.ELECTRONICS);
        this.warrantyMonths = 24;
    }

    public int getWarrantyMonths() {
        return warrantyMonths;
    }

    public void setWarrantyMonths(int warrantyMonths) {
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String toString() {
        return "ElectronicsProduct{sku="
                + getSku()
                + ", name="
                + getName()
                + ", qty="
                + getQuantity()
                + ", price="
                + getPrice()
                + ", warrantyMonths="
                + warrantyMonths
                + "}";
    }
}
