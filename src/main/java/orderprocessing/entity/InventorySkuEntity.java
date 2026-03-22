package orderprocessing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "inventory_sku")
public class InventorySkuEntity {

    @Id
    @Column(length = 64)
    private String sku;

    @Column(nullable = false)
    private int onHand;

    @Version
    private Long version;

    protected InventorySkuEntity() {}

    public InventorySkuEntity(String sku, int onHand) {
        this.sku = sku;
        this.onHand = onHand;
    }

    public String getSku() {
        return sku;
    }

    public int getOnHand() {
        return onHand;
    }

    public void setOnHand(int onHand) {
        this.onHand = onHand;
    }
}
