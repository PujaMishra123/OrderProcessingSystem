package orderprocessing.analytics;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public final class LoggingSearchAnalytics implements SearchAnalytics {

    private static final Logger log = LoggerFactory.getLogger(LoggingSearchAnalytics.class);

    @Override
    public void recordProductSearch(String actorIdOrAnonymous, String query, int resultCount) {
        log.info(
                "search_event ts={} actor={} query=\"{}\" resultCount={}",
                Instant.now(),
                actorIdOrAnonymous,
                query == null ? "" : query,
                resultCount);
    }
}
