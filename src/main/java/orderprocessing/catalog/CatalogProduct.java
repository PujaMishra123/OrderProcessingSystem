package orderprocessing.catalog;

import orderprocessing.domain.product.ProductCategory;

/** Browsable catalog row (search index), separate from cart {@link orderprocessing.domain.product.Product} lines. */
public record CatalogProduct(
        String sku, String name, ProductCategory category, String description, double listPrice) {}
