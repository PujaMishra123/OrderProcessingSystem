package orderprocessing.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import orderprocessing.auth.AuthService;
import orderprocessing.catalog.ProductSearchService;
import orderprocessing.checkout.CheckoutSessionRedisStore;
import orderprocessing.domain.order.OrderProcessing;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.domain.product.ProductFactory;
import orderprocessing.inventory.InventoryTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EcommerceManagerTest {

    @Mock
    private OrderProcessing orders;

    @Mock
    private ProductFactory productFactory;

    @Mock
    private InventoryTable inventory;

    @Mock
    private AuthService authService;

    @Mock
    private ProductSearchService productSearch;

    @Mock
    private CheckoutSessionRedisStore checkoutSessionRedis;

    @InjectMocks
    private EcommerceManager ecommerceManager;

    @Test
    void beginCheckout_whenCartEmpty_throws() {
        assertThatThrownBy(() -> ecommerceManager.beginCheckout("c1", Duration.ofMinutes(5)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void searchProducts_usesAnonymousActorWhenNotLoggedIn() {
        when(productSearch.search(eq("mouse"), eq("anonymous"))).thenReturn(List.of());

        ecommerceManager.searchProducts("mouse");

        verify(productSearch).search("mouse", "anonymous");
    }

    @Test
    void beginCheckout_reservesInventoryWithCartSnapshot() {
        ElectronicsProduct line = new ElectronicsProduct("SKU-1", "Item", 5.0, 2);
        when(productFactory.createProduct(
                        eq(ProductCategory.ELECTRONICS), eq("SKU-1"), eq("Item"), eq(5.0), eq(2)))
                .thenReturn(line);

        ecommerceManager.addToCart(ProductCategory.ELECTRONICS, "SKU-1", "Item", 5.0, 2);

        ecommerceManager.beginCheckout("customer-1", Duration.ofHours(1));

        verify(inventory)
                .reserveCheckout(anyString(), eq("customer-1"), any(Instant.class), eq(List.of(line)));
    }
}
