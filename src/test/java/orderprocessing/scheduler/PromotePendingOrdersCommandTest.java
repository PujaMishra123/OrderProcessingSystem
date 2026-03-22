package orderprocessing.scheduler;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import orderprocessing.domain.order.OrderProcessing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PromotePendingOrdersCommandTest {

    @Mock
    private OrderProcessing processing;

    @InjectMocks
    private PromotePendingOrdersCommand command;

    @Test
    void run_delegatesToOrderProcessing() {
        when(processing.promotePendingToProcessing()).thenReturn(2);

        command.run();

        verify(processing).promotePendingToProcessing();
    }
}
