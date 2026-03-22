package orderprocessing.domain.product;

import java.util.Objects;

public abstract class Product {

    private String sku;
    private String name;
    private double price;
    private int quantity;
    private int threshold;
    private ProductCategory category;

    protected Product() {}

    protected Product(String sku, String name, double price, int quantity, ProductCategory category) {
        Objects.requireNonNull(sku, "sku");
        if (sku.isBlank()) {
            throw new IllegalArgumentException("sku must not be blank");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1");
        }
        if (price < 0) {
            throw new IllegalArgumentException("price must not be negative");
        }
        Objects.requireNonNull(category, "category");
        this.sku = sku;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.category = category;
        this.threshold = 0;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getThreshold() {
        return threshold;
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category;
    }

    public double lineTotal() {
        return price * quantity;
    }

    public void validateForOrderLine() {
        if (sku == null || sku.isBlank()) {
            throw new IllegalStateException("sku is required");
        }
        if (quantity < 1) {
            throw new IllegalStateException("quantity must be at least 1");
        }
        if (price < 0) {
            throw new IllegalStateException("price must not be negative");
        }
        if (category == null) {
            throw new IllegalStateException("category is required");
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + "{sku="
                + sku
                + ", name="
                + name
                + ", qty="
                + quantity
                + ", price="
                + price
                + ", category="
                + category
                + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Product product = (Product) o;
        return Objects.equals(sku, product.sku)
                && Double.compare(price, product.price) == 0
                && quantity == product.quantity
                && threshold == product.threshold
                && Objects.equals(name, product.name)
                && category == product.category;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sku, name, price, quantity, threshold, category);
    }
}
