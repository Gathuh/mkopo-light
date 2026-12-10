CREATE TABLE notification_templates (
    id varchar(255) NOT NULL, event_type varchar(255) NOT NULL, channel varchar(255) NOT NULL,
    subject varchar(255) NOT NULL, body text NOT NULL, active boolean, created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_notification_template_event_channel (event_type, channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE notification_rules (
    id varchar(255) NOT NULL, event_type varchar(255) NOT NULL, channel varchar(255) NOT NULL,
    product_id varchar(255), customer_segment varchar(255), enabled boolean NOT NULL,
    created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), KEY idx_notification_rules_event_enabled (event_type, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE notification_logs (
    id varchar(255) NOT NULL, loan_id varchar(255) NOT NULL, customer_id varchar(255) NOT NULL,
    event_type varchar(255) NOT NULL, channel varchar(255) NOT NULL, recipient varchar(255), subject varchar(255),
    body text, status varchar(255) NOT NULL, failure_reason varchar(255), sent_at datetime(6),
    PRIMARY KEY (id), KEY idx_notification_logs_loan_id (loan_id),
    KEY idx_notification_logs_customer_id (customer_id), KEY idx_notification_logs_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
