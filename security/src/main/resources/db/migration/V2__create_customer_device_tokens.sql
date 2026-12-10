CREATE TABLE customer_device_tokens (
    id varchar(255) NOT NULL,
    customer_profile_id varchar(255) NOT NULL,
    token varchar(512) NOT NULL,
    platform varchar(32) NOT NULL,
    active boolean NOT NULL DEFAULT true,
    created_at datetime(6) NOT NULL,
    updated_at datetime(6) NOT NULL,
    last_seen_at datetime(6),
    revoked_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_customer_device_token (token),
    KEY idx_customer_device_tokens_profile_active (customer_profile_id, active),
    CONSTRAINT fk_customer_device_tokens_profile FOREIGN KEY (customer_profile_id) REFERENCES customer_profiles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
