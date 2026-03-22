package orderprocessing.scheduler;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import orderprocessing.domain.order.OrderProcessing;

public final class PendingOrderScheduler implements AutoCloseable {

    private static final int INTERVAL_MINUTES = 5;
    private static final int SHUTDOWN_AWAIT_SECONDS = 5;

    private final ScheduledExecutorService executor;

    public PendingOrderScheduler(Runnable promotionTask) {
        this.executor =
                Executors.newSingleThreadScheduledExecutor(
                        r -> {
                            Thread t = new Thread(r, "pending-order-promotion");
                            t.setDaemon(true);
                            return t;
                        });
        executor.scheduleAtFixedRate(
                promotionTask, INTERVAL_MINUTES, INTERVAL_MINUTES, TimeUnit.MINUTES);
    }

    public static PendingOrderScheduler forOrderProcessing(OrderProcessing processing) {
        return new PendingOrderScheduler(new PromotePendingOrdersCommand(processing));
    }

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_AWAIT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
