package orderprocessing.analytics;

/** Records product-search events for downstream analytics pipelines. */
public interface SearchAnalytics {

    void recordProductSearch(String actorIdOrAnonymous, String query, int resultCount);
}
