package orderprocessing.analytics;

import org.junit.jupiter.api.Test;

class LoggingSearchAnalyticsTest {

    @Test
    void recordProductSearch_invokesWithoutThrowing() {
        LoggingSearchAnalytics analytics = new LoggingSearchAnalytics();
        analytics.recordProductSearch("user-1", "keyboard", 4);
        analytics.recordProductSearch("anonymous", null, 0);
    }
}
