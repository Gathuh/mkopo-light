-- Development-only data. This is intentionally outside Flyway and is safe to re-run.
SET @now = NOW(6);
INSERT INTO notification_templates (id, event_type, channel, subject, body, active, created_at, updated_at)
SELECT 'template-dev-submitted-email', 'LOAN_CREATED', 'EMAIL', 'Loan application received', 'Application {{loanId}} for {{productName}} was received.', TRUE, @now, @now
WHERE NOT EXISTS (SELECT 1 FROM notification_templates WHERE id = 'template-dev-submitted-email');
INSERT INTO notification_templates (id, event_type, channel, subject, body, active, created_at, updated_at)
SELECT 'template-dev-payment-email', 'REPAYMENT_RECEIVED', 'EMAIL', 'Payment received', 'Payment {{paymentAmount}} was applied to loan {{loanId}}.', TRUE, @now, @now
WHERE NOT EXISTS (SELECT 1 FROM notification_templates WHERE id = 'template-dev-payment-email');
INSERT INTO notification_rules (id, event_type, channel, product_id, customer_segment, enabled, created_at, updated_at)
SELECT 'rule-dev-submitted-email', 'LOAN_CREATED', 'EMAIL', NULL, NULL, TRUE, @now, @now
WHERE NOT EXISTS (SELECT 1 FROM notification_rules WHERE id = 'rule-dev-submitted-email');
INSERT INTO notification_rules (id, event_type, channel, product_id, customer_segment, enabled, created_at, updated_at)
SELECT 'rule-dev-payment-email', 'REPAYMENT_RECEIVED', 'EMAIL', NULL, NULL, TRUE, @now, @now
WHERE NOT EXISTS (SELECT 1 FROM notification_rules WHERE id = 'rule-dev-payment-email');
