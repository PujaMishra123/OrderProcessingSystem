package orderprocessing.config;

import orderprocessing.inventory.InventoryTable;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@org.springframework.core.annotation.Order(0)
public class InventoryCatalogSeeder implements ApplicationRunner {

    private final InventoryTable inventory;

    public InventoryCatalogSeeder(InventoryTable inventory) {
        this.inventory = inventory;
    }

    @Override
    public void run(ApplicationArguments args) {
        inventory.setQuantity("SKU-100", 50);
        inventory.setQuantity("SKU-200", 100);
        inventory.setQuantity("SKU-300", 30);
        inventory.setQuantity("SKU-400", 15);
        inventory.setQuantity("SKU-501", 40);
        inventory.setQuantity("SKU-601", 10);
        inventory.setQuantity("SKU-RACE", 2);
    }
}
