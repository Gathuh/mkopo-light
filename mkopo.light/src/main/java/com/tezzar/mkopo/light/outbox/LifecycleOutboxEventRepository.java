package com.tezzar.mkopo.light.outbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LifecycleOutboxEventRepository extends JpaRepository<LifecycleOutboxEvent, String> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select event from LifecycleOutboxEvent event
            where (event.publicationStatus = :pending and event.availableAt <= :now)
               or (event.publicationStatus = :processing and event.lockExpiresAt <= :now)
            order by event.createdAt
            """)
    List<LifecycleOutboxEvent> findNextPublishable(
            @Param("pending") OutboxPublicationStatus pending,
            @Param("processing") OutboxPublicationStatus processing,
            @Param("now") LocalDateTime now,
            Pageable pageable);
}
