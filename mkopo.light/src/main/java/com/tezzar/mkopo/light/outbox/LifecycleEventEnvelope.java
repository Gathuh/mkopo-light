package com.tezzar.mkopo.light.outbox;

import java.time.Instant;
import java.util.Map;

/** Versioned, durable contract published by the lending outbox. */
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
