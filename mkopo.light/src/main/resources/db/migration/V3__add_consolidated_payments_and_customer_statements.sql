CREATE TABLE provider_payments (
    id varchar(255) NOT NULL,
    customer_id varchar(255) NOT NULL,
    amount decimal(19,4) NOT NULL,
    channel varchar(255) NOT NULL,
    provider varchar(255) NOT NULL,
    provider_reference varchar(255) NOT NULL,
    received_by_user_id varchar(255),
    paid_at datetime(6) NOT NULL,
    recorded_at datetime(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_provider_payments_provider_reference (provider_reference),
    KEY idx_provider_payments_customer_paid (customer_id, paid_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE repayments
    DROP INDEX uk_repayment_provider_reference,
    ADD COLUMN provider_payment_id varchar(255),
    ADD KEY idx_repayments_provider_payment (provider_payment_id),
    ADD CONSTRAINT fk_repayments_provider_payment
        FOREIGN KEY (provider_payment_id) REFERENCES provider_payments (id);

CREATE TABLE customer_statements (
    id varchar(255) NOT NULL,
    customer_id varchar(255) NOT NULL,
    cycle_start date NOT NULL,
    cycle_end date NOT NULL,
    generated_at datetime(6) NOT NULL,
    total_due decimal(19,4) NOT NULL,
    total_charges decimal(19,4) NOT NULL,
    total_payments decimal(19,4) NOT NULL,
    total_outstanding decimal(19,4) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_statement_cycle (customer_id, cycle_start, cycle_end),
    KEY idx_customer_statements_customer_cycle (customer_id, cycle_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE customer_statement_lines (
    id varchar(255) NOT NULL,
    customer_statement_id varchar(255) NOT NULL,
    loan_account_id varchar(255) NOT NULL,
    line_type varchar(255) NOT NULL,
    occurred_on date NOT NULL,
    amount decimal(19,4) NOT NULL,
    reference_id varchar(255),
    description varchar(500) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_customer_statement_lines_statement (customer_statement_id),
    KEY idx_customer_statement_lines_account (loan_account_id),
    CONSTRAINT fk_customer_statement_lines_statement
        FOREIGN KEY (customer_statement_id) REFERENCES customer_statements (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
