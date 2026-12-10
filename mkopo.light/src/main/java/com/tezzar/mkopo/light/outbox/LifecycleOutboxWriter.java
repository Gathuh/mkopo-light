package com.tezzar.mkopo.light.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LifecycleOutboxWriter {

    private static final int SCHEMA_VERSION = 1;
    private static final String PRODUCER = "mkopo.light";

    private final LifecycleOutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.loan-events}")
    private String topic;

    public void enqueue(
            String eventType,
            String aggregateType,
            String aggregateId,
            String applicationId,
            String actorId,
            Map<String, Object> payload,
            String idempotencyKey) {

        if (repository.existsByIdempotencyKey(idempotencyKey)) {
            return;
        }

        String eventId = UUID.randomUUID().toString();
        Instant occurredAt = Instant.now();
        LifecycleEventEnvelope envelope = new LifecycleEventEnvelope(
                eventId,
                SCHEMA_VERSION,
                eventType,
                occurredAt,
                PRODUCER,
                applicationId,
                new LifecycleEventEnvelope.EventAggregate(aggregateType, aggregateId),
                applicationId,
                new LifecycleEventEnvelope.EventActor(actorId == null ? "SYSTEM" : "USER", actorId),
                payload);
        LocalDateTime now = LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC);

        try {
            repository.save(LifecycleOutboxEvent.builder()
                    .id(eventId)
                    .eventType(eventType)
                    .schemaVersion(SCHEMA_VERSION)
                    .aggregateType(aggregateType)
                    .aggregateId(aggregateId)
                    .applicationId(applicationId)
                    .partitionKey(applicationId)
                    .topic(topic)
                    .occurredAt(now)
                    .payload(objectMapper.writeValueAsString(envelope))
                    .publicationStatus(OutboxPublicationStatus.PENDING)
                    .attemptCount(0)
                    .availableAt(now)
                    .idempotencyKey(idempotencyKey)
                    .createdAt(now)
                    .updatedAt(now)
                    .version(0L)
                    .build());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize lending lifecycle event", exception);
        } catch (DataIntegrityViolationException duplicate) {
            if (!repository.existsByIdempotencyKey(idempotencyKey)) {
                throw duplicate;
            }
        }
    }
}
