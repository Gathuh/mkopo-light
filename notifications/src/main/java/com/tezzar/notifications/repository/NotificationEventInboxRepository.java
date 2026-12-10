package com.tezzar.notifications.repository;

import com.tezzar.notifications.domain.NotificationEventInbox;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationEventInboxRepository extends JpaRepository<NotificationEventInbox, String> {
    Optional<NotificationEventInbox> findByEventId(String eventId);
}
