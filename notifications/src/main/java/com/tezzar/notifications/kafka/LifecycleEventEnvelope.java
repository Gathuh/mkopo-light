package com.tezzar.notifications.kafka;

import java.time.Instant;
import java.util.Map;

/** Version 1 contract published to loan-events by the lending transactional outbox. */
public record LifecycleEventEnvelope(
        String eventId,
        int schemaVersion,
        String eventType,
        Instant occurredAt,
        String producer,
        String partitionKey,
        EventAggregate aggregate,
        String correlationId,
        EventActor actor,
        Map<String, Object> payload) {

    public record EventAggregate(String type, String id) {
    }

    public record EventActor(String type, String id) {
    }
}
