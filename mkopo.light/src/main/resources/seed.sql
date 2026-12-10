-- Development-only data. This is intentionally outside Flyway and is safe to re-run.
-- Load db/dev/security.sql first; customer-001 is the linked security profile ID.
SET @now = NOW(6);

INSERT INTO products (id, product_name, product_description, product_status, capitalized, minimum_product_amount, maximum_product_amount, created_at, last_updated_at, created_by, last_updated_by)
SELECT 'product-dev-001', 'Development Loan', 'Small development catalog product', 'ACTIVE', FALSE, 100.00, 5000.00, @now, @now, 'admin-001', 'admin-001'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 'product-dev-001');

INSERT INTO fees (id, fee_type, calculation_type, value, timing, trigger_days, recurrence, status, created_at, last_updated_at, created_by, last_updated_by)
SELECT 'fee-dev-001', 'PROCESSING_FEE', 'PERCENTAGE', 5.00, 'UPFRONT', NULL, 'ONCE', 'ACTIVE', @now, @now, 'admin-001', 'admin-001'
WHERE NOT EXISTS (SELECT 1 FROM fees WHERE id = 'fee-dev-001');

INSERT INTO tenure_options (id, tenure_value, tenure_type, minimum_product_amount, maximum_product_amount, repayment_structure, installment_count, capitalized, status, created_at, last_updated_at, created_by, last_updated_by)
SELECT 'tenure-dev-001', 30, 'DAYS', 100.00, 5000.00, 'BULLET', 1, FALSE, 'ACTIVE', @now, @now, 'admin-001', 'admin-001'
WHERE NOT EXISTS (SELECT 1 FROM tenure_options WHERE id = 'tenure-dev-001');

INSERT INTO product_fees (id, product_id, fee_id, override_amount, override_rate, override_capitalized, attached_at)
SELECT 'product-fee-dev-001', 'product-dev-001', 'fee-dev-001', NULL, NULL, FALSE, @now
WHERE NOT EXISTS (SELECT 1 FROM product_fees WHERE id = 'product-fee-dev-001');
INSERT INTO product_tenure_options (id, product_id, tenure_id, attached_at)
SELECT 'product-tenure-dev-001', 'product-dev-001', 'tenure-dev-001', @now
WHERE NOT EXISTS (SELECT 1 FROM product_tenure_options WHERE id = 'product-tenure-dev-001');
INSERT INTO loan_limits (id, customer_id, max_amount, reserved_exposure, current_exposure, available_limit, version, notes, created_at, updated_at)
SELECT 'loan-limit-dev-001', 'customer-001', 5000.0000, 0.0000, 0.0000, 5000.0000, 0, 'Development limit', @now, @now
WHERE NOT EXISTS (SELECT 1 FROM loan_limits WHERE customer_id = 'customer-001');
