CREATE TABLE users (
    id varchar(255) NOT NULL, first_name varchar(255) NOT NULL, last_name varchar(255) NOT NULL,
    email varchar(255) NOT NULL, phone_number varchar(255) NOT NULL, password varchar(255) NOT NULL,
    role varchar(255), status varchar(255), created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_users_email (email), KEY idx_users_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE customer_profiles (
    id varchar(255) NOT NULL, user_id varchar(255) NOT NULL, customer_number varchar(255) NOT NULL,
    national_id varchar(255) NOT NULL, date_of_birth date NOT NULL, kyc_status varchar(255) NOT NULL,
    employment_status varchar(255), employer_name varchar(255), monthly_income decimal(19,4),
    monthly_expenses decimal(19,4), customer_segment varchar(255) NOT NULL, risk_grade varchar(255) NOT NULL,
    address_line1 varchar(255), city varchar(255), country varchar(255),
    email_notifications_enabled boolean NOT NULL, sms_notifications_enabled boolean NOT NULL,
    push_notifications_enabled boolean NOT NULL, preferred_notification_channel varchar(255) NOT NULL,
    created_at datetime(6), updated_at datetime(6),
    PRIMARY KEY (id), UNIQUE KEY uk_customer_profiles_user_id (user_id),
    UNIQUE KEY uk_customer_profiles_customer_number (customer_number),
    UNIQUE KEY uk_customer_profiles_national_id (national_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
