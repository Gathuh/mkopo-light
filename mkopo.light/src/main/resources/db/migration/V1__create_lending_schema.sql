CREATE TABLE products (
    id varchar(255) NOT NULL,
    product_name varchar(255), product_description varchar(255), product_status varchar(255),
    capitalized boolean, minimum_product_amount decimal(38,2), maximum_product_amount decimal(38,2),
    created_at datetime(6), last_updated_at datetime(6), created_by varchar(255), last_updated_by varchar(255),
    PRIMARY KEY (id), KEY idx_products_product_status (product_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE fees (
    id varchar(255) NOT NULL,
    fee_type varchar(255), calculation_type varchar(255), value decimal(38,2), timing varchar(255),
    trigger_days integer, recurrence varchar(255), status varchar(255),
    created_at datetime(6), last_updated_at datetime(6), created_by varchar(255), last_updated_by varchar(255),
    PRIMARY KEY (id), KEY idx_fees_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE tenure_options (
    id varchar(255) NOT NULL,
    tenure_value integer, tenure_type varchar(255), minimum_product_amount decimal(38,2),
    maximum_product_amount decimal(38,2), repayment_structure varchar(255), installment_count integer,
    capitalized boolean, status varchar(255), created_at datetime(6), last_updated_at datetime(6),
    created_by varchar(255), last_updated_by varchar(255),
    PRIMARY KEY (id), KEY idx_tenure_options_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_limits (
    id varchar(255) NOT NULL, customer_id varchar(255) NOT NULL, max_amount decimal(19,4) NOT NULL,
    reserved_exposure decimal(19,4) NOT NULL, current_exposure decimal(19,4) NOT NULL,
    available_limit decimal(19,4) NOT NULL, version bigint, notes varchar(255),
    created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_loan_limits_customer_id (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_applications (
    id varchar(255) NOT NULL, application_number varchar(255) NOT NULL,
    customer_id varchar(255) NOT NULL, customer_number varchar(255) NOT NULL,
    customer_kyc_status varchar(255) NOT NULL, customer_segment varchar(255) NOT NULL,
    customer_risk_grade varchar(255) NOT NULL, product_id varchar(255) NOT NULL,
    product_name varchar(255) NOT NULL, tenure_id varchar(255) NOT NULL,
    requested_principal decimal(19,4) NOT NULL, reserved_amount decimal(19,4) NOT NULL,
    effective_minimum_amount decimal(19,4) NOT NULL, effective_maximum_amount decimal(19,4) NOT NULL,
    billing_type varchar(255) NOT NULL, consolidated_due_day integer, capitalized boolean NOT NULL,
    upfront_fee_total decimal(19,4) NOT NULL, capitalized_fee_total decimal(19,4) NOT NULL,
    deferred_fee_total decimal(19,4) NOT NULL, net_disbursement decimal(19,4) NOT NULL,
    total_repayable decimal(19,4) NOT NULL, repayment_structure varchar(255) NOT NULL,
    pricing_date date NOT NULL, contractual_maturity_date date NOT NULL, maturity_date date NOT NULL,
    status varchar(255) NOT NULL, submitted_at datetime(6) NOT NULL, approved_at datetime(6),
    approved_by_user_id varchar(255), disbursed_at datetime(6), loan_account_id varchar(255),
    rejected_at datetime(6), rejected_by_user_id varchar(255), rejection_reason varchar(255),
    cancelled_at datetime(6), cancelled_by_user_id varchar(255), cancellation_reason varchar(255),
    version bigint, created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_loan_application_number (application_number),
    KEY idx_loan_applications_customer_submitted (customer_id, submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_accounts (
    id varchar(255) NOT NULL, account_number varchar(255) NOT NULL, application_id varchar(255) NOT NULL,
    customer_id varchar(255) NOT NULL, customer_number varchar(255) NOT NULL, product_id varchar(255) NOT NULL,
    product_name varchar(255) NOT NULL, tenure_id varchar(255) NOT NULL,
    principal_amount decimal(19,4) NOT NULL, net_disbursement decimal(19,4) NOT NULL,
    total_repayable decimal(19,4) NOT NULL, outstanding_balance decimal(19,4) NOT NULL,
    total_repaid decimal(19,4) NOT NULL, billing_type varchar(255) NOT NULL,
    consolidated_due_day integer, repayment_structure varchar(255) NOT NULL,
    contractual_maturity_date date NOT NULL, maturity_date date NOT NULL, status varchar(255) NOT NULL,
    disbursed_at datetime(6) NOT NULL, disbursed_by_user_id varchar(255) NOT NULL,
    version bigint, created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_loan_account_number (account_number),
    UNIQUE KEY uk_loan_account_application (application_id),
    KEY idx_loan_accounts_customer_disbursed (customer_id, disbursed_at), KEY idx_loan_accounts_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE disbursements (
    id varchar(255) NOT NULL, application_id varchar(255) NOT NULL, loan_account_id varchar(255) NOT NULL,
    amount decimal(19,4) NOT NULL, provider varchar(255) NOT NULL, destination_reference varchar(255) NOT NULL,
    provider_reference varchar(255) NOT NULL, status varchar(255) NOT NULL,
    disbursed_by_user_id varchar(255) NOT NULL, requested_at datetime(6) NOT NULL,
    completed_at datetime(6), failure_reason varchar(255),
    PRIMARY KEY (id), UNIQUE KEY uk_disbursement_application (application_id),
    UNIQUE KEY uk_disbursement_reference (provider_reference), UNIQUE KEY uk_disbursement_account (loan_account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE repayments (
    id varchar(255) NOT NULL, loan_account_id varchar(255) NOT NULL, amount decimal(19,4) NOT NULL,
    channel varchar(255) NOT NULL, provider varchar(255) NOT NULL, provider_reference varchar(255) NOT NULL,
    received_by_user_id varchar(255), paid_at datetime(6) NOT NULL, recorded_at datetime(6) NOT NULL,
    status varchar(255) NOT NULL, fee_amount_applied decimal(19,4) NOT NULL,
    charge_amount_applied decimal(19,4) NOT NULL, principal_amount_applied decimal(19,4) NOT NULL,
    balance_after_payment decimal(19,4) NOT NULL, account_status_after_payment varchar(255) NOT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_repayment_provider_reference (provider_reference),
    KEY idx_repayments_account_paid (loan_account_id, paid_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE fee_tiers (
    id varchar(255) NOT NULL, minimum_amount decimal(38,2), maximum_amount decimal(38,2),
    tier_calculation_type varchar(255), tier_amount decimal(38,2), tier_rate decimal(38,2), fee_id varchar(255),
    PRIMARY KEY (id), KEY idx_fee_tiers_fee_id (fee_id),
    CONSTRAINT fk_fee_tiers_fee FOREIGN KEY (fee_id) REFERENCES fees (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product_fees (
    id varchar(255) NOT NULL, product_id varchar(255), fee_id varchar(255),
    override_amount decimal(38,2), override_rate decimal(38,2), override_capitalized boolean, attached_at datetime(6),
    PRIMARY KEY (id), KEY idx_product_fees_product_id (product_id), KEY idx_product_fees_fee_id (fee_id),
    CONSTRAINT fk_product_fees_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_product_fees_fee FOREIGN KEY (fee_id) REFERENCES fees (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE tenure_fees (
    id varchar(255) NOT NULL, tenure_id varchar(255) NOT NULL, fee_id varchar(255) NOT NULL,
    fee_resolution_mode varchar(255) NOT NULL, attached_at datetime(6) NOT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_tenure_fee (tenure_id, fee_id), KEY idx_tenure_fees_fee_id (fee_id),
    CONSTRAINT fk_tenure_fees_tenure FOREIGN KEY (tenure_id) REFERENCES tenure_options (id),
    CONSTRAINT fk_tenure_fees_fee FOREIGN KEY (fee_id) REFERENCES fees (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product_tenure_options (
    id varchar(255) NOT NULL, product_id varchar(255), tenure_id varchar(255), attached_at datetime(6),
    PRIMARY KEY (id), KEY idx_product_tenure_options_product_id (product_id),
    KEY idx_product_tenure_options_tenure_id (tenure_id),
    CONSTRAINT fk_product_tenure_options_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_product_tenure_options_tenure FOREIGN KEY (tenure_id) REFERENCES tenure_options (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_application_fee_snapshots (
    id varchar(255) NOT NULL, application_id varchar(255) NOT NULL, fee_id varchar(255) NOT NULL,
    fee_type varchar(255) NOT NULL, calculation_type varchar(255) NOT NULL, timing varchar(255) NOT NULL,
    configured_value decimal(19,4), calculated_amount decimal(19,4) NOT NULL, trigger_days integer,
    recurrence varchar(255), capitalized boolean NOT NULL, contingent boolean NOT NULL,
    included_in_total_repayable boolean NOT NULL, source varchar(255) NOT NULL, resolution_mode varchar(255),
    PRIMARY KEY (id), KEY idx_application_fee_snapshots_application_id (application_id),
    CONSTRAINT fk_application_fee_snapshots_application FOREIGN KEY (application_id) REFERENCES loan_applications (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_application_installment_snapshots (
    id varchar(255) NOT NULL, application_id varchar(255) NOT NULL, installment_number integer NOT NULL,
    contractual_due_date date NOT NULL, due_date date NOT NULL, principal_due decimal(19,4) NOT NULL,
    fee_due decimal(19,4) NOT NULL, total_due decimal(19,4) NOT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_application_installment_number (application_id, installment_number),
    CONSTRAINT fk_application_installments_application FOREIGN KEY (application_id) REFERENCES loan_applications (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_account_fee_snapshots (
    id varchar(255) NOT NULL, loan_account_id varchar(255) NOT NULL, source_fee_id varchar(255) NOT NULL,
    fee_type varchar(255) NOT NULL, calculation_type varchar(255) NOT NULL, timing varchar(255) NOT NULL,
    configured_value decimal(19,4), calculated_amount decimal(19,4) NOT NULL, trigger_days integer,
    recurrence varchar(255) NOT NULL, capitalized boolean NOT NULL, contingent boolean NOT NULL,
    included_in_total_repayable boolean NOT NULL, source varchar(255) NOT NULL, resolution_mode varchar(255),
    PRIMARY KEY (id), UNIQUE KEY uk_account_fee_snapshot (loan_account_id, source_fee_id),
    CONSTRAINT fk_account_fee_snapshots_account FOREIGN KEY (loan_account_id) REFERENCES loan_accounts (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_account_installments (
    id varchar(255) NOT NULL, loan_account_id varchar(255) NOT NULL, installment_number integer NOT NULL,
    contractual_due_date date NOT NULL, due_date date NOT NULL, principal_due decimal(19,4) NOT NULL,
    fee_due decimal(19,4) NOT NULL, total_due decimal(19,4) NOT NULL,
    principal_paid decimal(19,4) NOT NULL, fee_paid decimal(19,4) NOT NULL,
    total_paid decimal(19,4) NOT NULL, outstanding_amount decimal(19,4) NOT NULL,
    status varchar(255) NOT NULL, paid_at datetime(6), last_payment_at datetime(6), version bigint,
    PRIMARY KEY (id), UNIQUE KEY uk_account_installment_number (loan_account_id, installment_number),
    CONSTRAINT fk_account_installments_account FOREIGN KEY (loan_account_id) REFERENCES loan_accounts (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan_account_charges (
    id varchar(255) NOT NULL, loan_account_id varchar(255) NOT NULL, fee_snapshot_id varchar(255) NOT NULL,
    installment_id varchar(255), charge_type varchar(255) NOT NULL, fee_type varchar(255) NOT NULL,
    charge_date date NOT NULL, due_date date, amount decimal(19,4) NOT NULL, paid_amount decimal(19,4) NOT NULL,
    outstanding_amount decimal(19,4) NOT NULL, status varchar(255) NOT NULL, idempotency_key varchar(255) NOT NULL,
    paid_at datetime(6), version bigint,
    PRIMARY KEY (id), UNIQUE KEY uk_account_charge_idempotency (loan_account_id, idempotency_key),
    KEY idx_account_charges_account_status_due_charge (loan_account_id, status, due_date, charge_date),
    CONSTRAINT fk_account_charges_account FOREIGN KEY (loan_account_id) REFERENCES loan_accounts (id),
    CONSTRAINT fk_account_charges_fee_snapshot FOREIGN KEY (fee_snapshot_id) REFERENCES loan_account_fee_snapshots (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE repayment_allocations (
    id varchar(255) NOT NULL, repayment_id varchar(255) NOT NULL, installment_id varchar(255), charge_id varchar(255),
    allocation_type varchar(255) NOT NULL, amount decimal(19,4) NOT NULL,
    PRIMARY KEY (id), KEY idx_repayment_allocations_repayment_id (repayment_id),
    CONSTRAINT fk_repayment_allocations_repayment FOREIGN KEY (repayment_id) REFERENCES repayments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
