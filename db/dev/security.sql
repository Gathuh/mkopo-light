-- Development-only data. This is intentionally outside Flyway and is safe to re-run.
-- All seeded accounts use the BCrypt hash below for password: password
SET @now = NOW(6);
SET @password_hash = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';

INSERT INTO users (id, first_name, last_name, email, phone_number, password, role, status, created_at, updated_at)
SELECT 'admin-001', 'Dev', 'Admin', 'admin@example.test', '+255700000001', @password_hash, 'ADMIN', 'ACTIVE', @now, @now
WHERE NOT EXISTS (SELECT 1 FROM users WHERE id = 'admin-001' OR email = 'admin@example.test');
INSERT INTO users (id, first_name, last_name, email, phone_number, password, role, status, created_at, updated_at)
SELECT 'officer-001', 'Dev', 'Officer', 'officer@example.test', '+255700000002', @password_hash, 'LOAN_OFFICER', 'ACTIVE', @now, @now
WHERE NOT EXISTS (SELECT 1 FROM users WHERE id = 'officer-001' OR email = 'officer@example.test');
INSERT INTO users (id, first_name, last_name, email, phone_number, password, role, status, created_at, updated_at)
SELECT 'customer-user-001', 'Dev', 'Customer', 'customer@example.test', '+255700000003', @password_hash, 'CUSTOMER', 'ACTIVE', @now, @now
WHERE NOT EXISTS (SELECT 1 FROM users WHERE id = 'customer-user-001' OR email = 'customer@example.test');

INSERT INTO customer_profiles (id, user_id, customer_number, national_id, date_of_birth, kyc_status,
 employment_status, employer_name, monthly_income, monthly_expenses, customer_segment, risk_grade,
 address_line1, city, country, email_notifications_enabled, sms_notifications_enabled, push_notifications_enabled,
 preferred_notification_channel, statement_notification_day, statement_notification_channel,
 consolidated_statement_notifications_enabled, created_at, updated_at)
SELECT 'customer-001', 'customer-user-001', 'CUST-DEV-001', 'DEV-NID-001', '1990-01-01', 'VERIFIED',
 'EMPLOYED', 'Development Employer', 2500000.0000, 800000.0000, 'STANDARD', 'A',
 '1 Development Street', 'Dar es Salaam', 'TZ', TRUE, TRUE, FALSE, 'EMAIL', 1, 'EMAIL', TRUE, @now, @now
WHERE NOT EXISTS (SELECT 1 FROM customer_profiles WHERE id = 'customer-001' OR user_id = 'customer-user-001');
