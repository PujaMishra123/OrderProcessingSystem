package orderprocessing.catalog;

import java.util.List;
import orderprocessing.entity.ProductEntity;
import orderprocessing.repository.ProductEntityRepository;
import org.springframework.stereotype.Component;

@Component
public final class ProductCatalogAccess {

    private final ProductEntityRepository products;

    public ProductCatalogAccess(ProductEntityRepository products) {
        this.products = products;
    }

    /** Case-insensitive match on SKU, name, description, or category (same semantics as prior in-memory catalog). */
    public List<CatalogProduct> findMatching(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return List.of();
        }
        String q = rawQuery.trim();
        return products.searchByTerm(q).stream().map(ProductCatalogAccess::toCatalogProduct).toList();
    }

    private static CatalogProduct toCatalogProduct(ProductEntity e) {
        return new CatalogProduct(e.getSku(), e.getName(), e.getCategory(), e.getDescription(), e.getListPrice());
    }
}
