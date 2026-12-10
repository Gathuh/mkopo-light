ALTER TABLE customer_profiles
    ADD COLUMN consolidated_statement_notifications_enabled boolean NOT NULL DEFAULT false;
