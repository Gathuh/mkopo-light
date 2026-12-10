# Project summary

## What is implemented

The repository contains five Gradle modules: Eureka discovery, a Spring Cloud Gateway MVC gateway, security-service, `mkopo.light` lending, and notifications. Current application ports are 8761, 9000, 9083, 9081, and 9082 respectively.

The lending service persists products, fees, tenures, limits, applications, accounts, provider payments, repayments, statements, lifecycle outbox records, schedules, charges, and allocation records. Notifications consumes lifecycle events from Kafka, resolves consented email/SMS/push recipients from security-service, applies active rules/templates, persists delivery status, and supports retry-oriented failure propagation.

## Security delivered

- BCrypt password storage for every new user and public customer registration.
- Email/password login for ACTIVE users only, issuing a 30-minute HMAC JWT with a subject and `ROLE_*` claim.
- JWT resource-server validation at gateway, security-service, lending, and notifications. Direct service paths are protected as well as gateway paths.
- Role checks: user CRUD and notification management are ADMIN-only; catalog/limits/repayments are staff-only; customer submission is CUSTOMER-only; approval and rejection are staff-only.
- Loan customer/approval/rejection/cancellation actors are taken from JWT subjects rather than client-supplied IDs.
- Security internal APIs and the PII notification-contact lookup require the `INTERNAL_SERVICE_TOKEN` bearer credential. Lending and notifications attach that value through Feign.

## Operational requirements

Use distinct production values for `JWT_SECRET` and `INTERNAL_SERVICE_TOKEN` in every service. The checked-in defaults are strictly for local development. TLS, secret rotation, network segmentation, rate limiting, and externally managed SMTP/SMS/Firebase credentials remain deployment responsibilities.

Schemas are Flyway-managed. Development records are supplied separately in `db/dev/security.sql`, `mkopo.light/src/main/resources/seed.sql`, and `db/dev/notifications.sql`; they are idempotent and not run automatically.

## Validation status

Focused unit coverage exercises BCrypt user creation and BCrypt login/status rejection. Existing lending repayment/statement and notification tests remain part of the Gradle suite. `./gradlew test` is the authoritative full validation command; it requires any integration dependencies configured by the existing tests.

## Known limitations

JWTs are symmetric HMAC tokens, so all validating services share one secret. This is practical for the current architecture but a production deployment should replace it with an asymmetric issuer/JWK setup and a real client-credentials identity system. Role checks are implemented at HTTP boundaries; customers should still be served through the gateway and direct service ports should be firewalled. No automatic password migration exists for legacy plaintext database rows; reset/recreate those development users before enabling login.
