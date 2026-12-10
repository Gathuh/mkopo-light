CREATE TABLE notification_event_inbox (
    id varchar(255) NOT NULL,
    event_id varchar(255) NOT NULL,
    event_type varchar(255) NOT NULL,
    received_at datetime(6) NOT NULL,
    processed_at datetime(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_notification_event_inbox_event_id (event_id),
    KEY idx_notification_event_inbox_processed_at (processed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE notification_logs
    ADD COLUMN source_event_id varchar(255),
    ADD COLUMN delivery_attempt_count int NOT NULL DEFAULT 0,
    ADD COLUMN last_attempt_at datetime(6),
    ADD COLUMN next_retry_at datetime(6),
    ADD CONSTRAINT uk_notification_log_event_channel_recipient
        UNIQUE (source_event_id, channel, recipient);
