ALTER TABLE customer_profiles
    ADD COLUMN statement_notification_day integer NOT NULL DEFAULT 1,
    ADD COLUMN statement_notification_channel varchar(255) NOT NULL DEFAULT 'SMS';
