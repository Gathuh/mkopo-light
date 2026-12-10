package com.tezzar.notifications.repository;

import com.tezzar.notifications.domain.NotificationLog;
import com.tezzar.notifications.domain.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tezzar.notifications.domain.enums.NotificationChannel;

import java.util.List;
import java.util.Optional;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, String> {
    List<NotificationLog> findByLoanId(String loanId);
    List<NotificationLog> findByCustomerId(String customerId);
    List<NotificationLog> findByStatus(NotificationStatus status);
    Optional<NotificationLog> findBySourceEventIdAndChannelAndRecipient(
            String sourceEventId, NotificationChannel channel, String recipient);
}
