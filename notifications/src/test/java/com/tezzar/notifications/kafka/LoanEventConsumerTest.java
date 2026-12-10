package com.tezzar.notifications.kafka;

import com.tezzar.notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LoanEventConsumerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private LoanEventConsumer consumer;

    @Test
    void consumePassesEnvelopeToNotificationService() {
        LifecycleEventEnvelope event = sampleEvent();

        consumer.consume(event, "loan-events", 0, 10L);

        verify(notificationService).processEvent(event);
    }

    @Test
    void consumePropagatesServiceExceptionsForKafkaRetryAndDltHandling() {
        LifecycleEventEnvelope event = sampleEvent();
        doThrow(new RuntimeException("channel down")).when(notificationService).processEvent(event);

        assertThrows(RuntimeException.class,
                () -> consumer.consume(event, "loan-events", 0, 11L));
    }

    private LifecycleEventEnvelope sampleEvent() {
        return new LifecycleEventEnvelope(
                "event-1", 1, "loan.account.overdue", Instant.now(), "mkopo.light", "application-1",
                new LifecycleEventEnvelope.EventAggregate("LOAN_ACCOUNT", "loan-1"),
                "application-1", new LifecycleEventEnvelope.EventActor("SYSTEM", null),
                Map.of("loanAccountId", "loan-1", "customerId", "customer-1", "productId", "product-1",
                        "productName", "Starter Loan", "outstandingBalance", "300.00"));
    }
}
