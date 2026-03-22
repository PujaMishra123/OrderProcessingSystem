package orderprocessing.domain.order;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import orderprocessing.domain.product.Product;

public final class Order {

    private final String id;
    private final String customerId;
    private final List<Product> products;
    private OrderStatus status;
    private final Instant createdAt;

    private Order(String id, Instant createdAt, String customerId, List<Product> products, OrderStatus status) {
        this.id = Objects.requireNonNull(id, "id");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        if (products == null || products.isEmpty()) {
            throw new IllegalArgumentException("order must contain at least one product line");
        }
        for (Product p : products) {
            Objects.requireNonNull(p, "product").validateForOrderLine();
        }
        this.products = List.copyOf(products);
        this.status = Objects.requireNonNull(status, "status");
    }

    /** Reload from persistence (Hibernate). */
    public static Order reconstruct(
            String id, Instant createdAt, String customerId, List<Product> products, OrderStatus status) {
        return new Order(id, createdAt, customerId, products, status);
    }

    public static Builder builder(String customerId) {
        return new Builder(customerId);
    }

    public static final class Builder {

        private final String customerId;
        private final List<Product> lines = new ArrayList<>();

        private Builder(String customerId) {
            this.customerId = Objects.requireNonNull(customerId, "customerId");
        }

        public Builder addProduct(Product product) {
            lines.add(Objects.requireNonNull(product, "product"));
            return this;
        }

        public Builder addAllProducts(List<Product> products) {
            if (products != null) {
                for (Product p : products) {
                    lines.add(Objects.requireNonNull(p, "product"));
                }
            }
            return this;
        }

        public Order build() {
            if (lines.isEmpty()) {
                throw new IllegalStateException("order must contain at least one product line");
            }
            for (Product p : lines) {
                p.validateForOrderLine();
            }
            return new Order(
                    UUID.randomUUID().toString(),
                    Instant.now(),
                    customerId,
                    lines,
                    OrderStatus.PENDING);
        }
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public List<Product> getProducts() {
        return Collections.unmodifiableList(products);
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public double totalAmount() {
        return products.stream().mapToDouble(Product::lineTotal).sum();
    }

    @Override
    public String toString() {
        return "Order{id="
                + id
                + ", customer="
                + customerId
                + ", status="
                + status
                + ", total="
                + totalAmount()
                + ", products="
                + products
                + "}";
    }
}
