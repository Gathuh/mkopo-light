package com.tezzar.mkopo.light.outbox;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class LifecycleOutboxPublisher {

    private final LifecycleOutboxPublicationService publicationService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${loan.outbox.publish-delay-ms:5000}")
    public void publishAvailableEvents() {
        for (int index = 0; index < 25; index++) {
            var claimed = publicationService.claimNext();
            if (claimed.isEmpty()) {
                return;
            }

            LifecycleOutboxEvent event = claimed.get();
            try {
                Map<String, Object> envelope = objectMapper.readValue(
                        event.getPayload(), new TypeReference<>() { });
                kafkaTemplate.send(event.getTopic(), event.getPartitionKey(), envelope).get();
                publicationService.markPublished(event.getId());
            } catch (Exception exception) {
                publicationService.reschedule(event.getId(), exception.getMessage());
                log.warn("Lifecycle event {} was not published; it will be retried", event.getId());
            }
        }
    }
}
