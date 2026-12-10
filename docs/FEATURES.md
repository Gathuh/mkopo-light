# Features and current status

## Lending

`mkopo.light` supports catalog configuration (products, fees, tenures), pricing quotes, customer limits, loan application snapshots, approval/disbursement, account schedules and charges, provider and consolidated payments, repayment allocations, and generated customer statements. Lifecycle events are recorded to an outbox and published to Kafka.

The application flow starts as `SUBMITTED`; staff approval currently performs the configured disbursement path and produces the account. Cancellation is allowed only before disbursement. Servicing schedules use the configured cron values in `application.yaml`.

## Notifications

Notifications consumes mapped lending lifecycle events, de-duplicates inbox records, selects enabled rules/templates, and records delivery attempts. Email, SMS, and push channels are present, but successful external delivery depends on valid SMTP/Firebase/provider configuration. A missing or failing security contact call is deliberately propagated so Kafka retry/DLT policy can handle it.

## Security

Passwords created through registration or admin user creation use BCrypt. `POST /security/auth/register` cannot create staff roles. `POST /security/auth/login` issues signed JWT access tokens only after checking ACTIVE status. Gateway, lending, notifications, and security all validate Bearer JWTs, preventing a direct service port from bypassing authentication.

Role policies are explicitly configured for administrative catalog, user, notification, limit, and repayment operations. Customer loan submission and staff approval/rejection use the token subject as their actor. Internal security endpoints, including PII notification contact lookup, require a separate service bearer token supplied by Feign.

## Development data and testing

Flyway creates schemas. Three idempotent non-Flyway scripts seed linked users/profiles, catalog/limits, and notification templates/rules. See the README for ordering and development credentials.

Focused tests cover BCrypt persistence and login rejection for non-ACTIVE users. Existing lending tests cover repayment/statement behavior and notification tests cover consumer/orchestration behavior. Run `./gradlew test` for the actual suite; do not infer coverage percentages from this document.

## Production gaps

The repository does not provide TLS termination, secret rotation, an asymmetric JWK issuer, rate limiting, user self-service password reset, or real SMS credentials. The shared-HMAC JWT key and internal token must be securely injected and rotated by the deployment environment. Firewall direct service ports and never use local-default secrets or seed credentials in production.
