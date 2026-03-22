package orderprocessing.config;

import static org.mockito.Mockito.verify;

import orderprocessing.inventory.InventoryTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

@ExtendWith(MockitoExtension.class)
class InventoryCatalogSeederTest {

    @Mock
    private InventoryTable inventory;

    private InventoryCatalogSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new InventoryCatalogSeeder(inventory);
    }

    @Test
    void run_setsExpectedSkuQuantities() {
        seeder.run(new DefaultApplicationArguments(new String[] {}));

        verify(inventory).setQuantity("SKU-100", 50);
        verify(inventory).setQuantity("SKU-200", 100);
        verify(inventory).setQuantity("SKU-300", 30);
        verify(inventory).setQuantity("SKU-400", 15);
        verify(inventory).setQuantity("SKU-501", 40);
        verify(inventory).setQuantity("SKU-601", 10);
        verify(inventory).setQuantity("SKU-RACE", 2);
    }
}
