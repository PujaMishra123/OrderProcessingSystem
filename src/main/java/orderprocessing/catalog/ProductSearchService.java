package orderprocessing.catalog;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import orderprocessing.analytics.SearchAnalytics;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class ProductSearchService {

    private final ProductCatalogAccess catalog;
    private final SearchAnalytics analytics;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final int ttlSeconds;

    public ProductSearchService(
            ProductCatalogAccess catalog,
            SearchAnalytics analytics,
            StringRedisTemplate redis,
            ObjectMapper objectMapper,
            @Value("${cache.catalog-ttl-seconds:120}") int ttlSeconds) {
        this.catalog = catalog;
        this.analytics = analytics;
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.ttlSeconds = ttlSeconds;
    }

    public List<CatalogProduct> search(String query, String actorIdOrAnonymous) {
        String actor = actorIdOrAnonymous == null ? "anonymous" : actorIdOrAnonymous;
        String slug =
                query == null
                        ? "empty"
                        : Integer.toHexString(query.toLowerCase(Locale.ROOT).trim().hashCode());
        String key = "catalog:search:" + slug;
        try {
            String json = redis.opsForValue().get(key);
            if (json != null) {
                return objectMapper.readValue(json, new TypeReference<List<CatalogProduct>>() {});
            }
        } catch (Exception ignored) {
            // miss cache on any parse issue
        }
        List<CatalogProduct> hits = catalog.findMatching(query);
        analytics.recordProductSearch(actor, query, hits.size());
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(hits), Duration.ofSeconds(ttlSeconds));
        } catch (Exception ignored) {
            // still return hits
        }
        return hits;
    }
}
