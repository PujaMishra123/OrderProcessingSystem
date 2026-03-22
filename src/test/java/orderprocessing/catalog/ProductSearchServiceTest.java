package orderprocessing.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import orderprocessing.analytics.SearchAnalytics;
import orderprocessing.domain.product.ProductCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class ProductSearchServiceTest {

    @Mock
    private ProductCatalogAccess catalog;

    @Mock
    private SearchAnalytics analytics;

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> valueOps;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ProductSearchService searchService;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(valueOps);
        searchService = new ProductSearchService(catalog, analytics, redis, objectMapper, 120);
    }

    @Test
    void search_cacheMiss_queriesCatalogAndRecordsAnalytics() throws Exception {
        when(valueOps.get(anyString())).thenReturn(null);
        CatalogProduct hit = new CatalogProduct("SKU-1", "Pen", ProductCategory.OTHER, "Blue", 1.0);
        when(catalog.findMatching("pen")).thenReturn(List.of(hit));

        List<CatalogProduct> out = searchService.search("pen", "u1");

        assertThat(out).containsExactly(hit);
        verify(analytics).recordProductSearch("u1", "pen", 1);
        verify(valueOps).set(anyString(), eq(objectMapper.writeValueAsString(List.of(hit))), eq(Duration.ofSeconds(120)));
    }

    @Test
    void search_nullActor_usesAnonymous() {
        when(valueOps.get(anyString())).thenReturn(null);
        when(catalog.findMatching("x")).thenReturn(List.of());

        searchService.search("x", null);

        verify(analytics).recordProductSearch("anonymous", "x", 0);
    }

    @Test
    void search_cacheHit_skipsCatalog() throws Exception {
        CatalogProduct hit = new CatalogProduct("SKU-1", "Pen", ProductCategory.OTHER, "Blue", 1.0);
        String json = objectMapper.writeValueAsString(List.of(hit));
        when(valueOps.get(anyString())).thenReturn(json);

        List<CatalogProduct> out = searchService.search("pen", "u1");

        assertThat(out).containsExactly(hit);
        verify(catalog, never()).findMatching(anyString());
        verify(analytics, never()).recordProductSearch(anyString(), anyString(), anyInt());
    }
}
