package com.tezzar.mkopo.light.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LifecycleOutboxPublicationService {

    private static final String PUBLISHER_ID = "lending-outbox-publisher";

    private final LifecycleOutboxEventRepository repository;

    @Transactional
    public Optional<LifecycleOutboxEvent> claimNext() {
        LocalDateTime now = LocalDateTime.now();
        return repository.findNextPublishable(
                        OutboxPublicationStatus.PENDING,
                        OutboxPublicationStatus.PROCESSING,
                        now,
                        PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .map(event -> {
                    event.setPublicationStatus(OutboxPublicationStatus.PROCESSING);
                    event.setAttemptCount(event.getAttemptCount() + 1);
                    event.setLockedBy(PUBLISHER_ID);
                    event.setLockExpiresAt(now.plusMinutes(1));
                    event.setUpdatedAt(now);
                    return event;
                });
    }

    @Transactional
    public void markPublished(String eventId) {
        LifecycleOutboxEvent event = repository.findById(eventId).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        event.setPublicationStatus(OutboxPublicationStatus.PUBLISHED);
        event.setPublishedAt(now);
        event.setLockedBy(null);
        event.setLockExpiresAt(null);
        event.setLastError(null);
        event.setUpdatedAt(now);
    }

    @Transactional
    public void reschedule(String eventId, String failure) {
        LifecycleOutboxEvent event = repository.findById(eventId).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        long delaySeconds = Math.min(300, 1L << Math.min(8, event.getAttemptCount()));
        event.setPublicationStatus(OutboxPublicationStatus.PENDING);
        event.setAvailableAt(now.plusSeconds(delaySeconds));
        event.setLockedBy(null);
        event.setLockExpiresAt(null);
        event.setLastError(failure == null ? "Kafka publication failed" : failure.substring(0, Math.min(2048, failure.length())));
        event.setUpdatedAt(now);
    }
}
