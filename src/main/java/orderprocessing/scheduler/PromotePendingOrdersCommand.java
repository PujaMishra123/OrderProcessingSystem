package orderprocessing.scheduler;

import orderprocessing.domain.order.OrderProcessing;

public final class PromotePendingOrdersCommand implements Runnable {

    private final OrderProcessing processing;

    public PromotePendingOrdersCommand(OrderProcessing processing) {
        this.processing = processing;
    }

    @Override
    public void run() {
        processing.promotePendingToProcessing();
    }
}
