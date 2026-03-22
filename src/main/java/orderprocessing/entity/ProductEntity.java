package orderprocessing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import orderprocessing.domain.product.ProductCategory;

@Entity
@Table(name = "product")
public class ProductEntity {

    @Id
    @Column(length = 64)
    private String sku;

    @Column(nullable = false, length = 256)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProductCategory category;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private double listPrice;

    protected ProductEntity() {}

    public ProductEntity(
            String sku, String name, ProductCategory category, String description, double listPrice) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.description = description;
        this.listPrice = listPrice;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public double getListPrice() {
        return listPrice;
    }
}
