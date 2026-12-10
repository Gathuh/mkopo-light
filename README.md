# Mkopo lending services

A Java 21, Spring Boot multi-service lending application. The services own separate MySQL schemas, use Flyway for schema changes, publish lending lifecycle events to Kafka, and are discovered through Eureka.

## Ports and entry points

| Service | Port | Purpose |
|---|---:|---|
| discovery | 8761 | Eureka registry |
| gateway | 9000 | public gateway and aggregated Swagger |
| security-service | 9083 | registration, login, users, customer profiles |
| mkopo.light | 9081 | catalog, applications, accounts, repayments, statements |
| notifications | 9082 | notification templates, rules, and logs |

Gateway routes are `/security/**`, `/mkopo/**`, and `/notifications/**`. Direct service ports are also JWT-protected; they are useful for operations but should be network-restricted in deployment.

## Startup

1. Provide MySQL databases `mkopo_security_db`, `mkopo_lending_db`, and `mkopo_notifications_db`, plus Kafka. `docker compose up -d` starts the repository infrastructure where configured.
2. Set production environment variables before starting any service:
   - `JWT_SECRET`: a unique base64-encoded HMAC key of at least 32 bytes, shared by gateway and all three application services.
   - `JWT_ISSUER`: optional issuer label, default `mkopo-security`.
   - `INTERNAL_SERVICE_TOKEN`: a strong shared secret for the lending and notification services to call security-service internal APIs.
   - Database, Kafka, SMTP, and Firebase variables as applicable in each `application.yaml`.
3. The checked-in `JWT_SECRET` and `INTERNAL_SERVICE_TOKEN` defaults are labelled **local development only**. They must never be used outside a local environment.
4. Start, in separate terminals: `./gradlew :discovery:bootRun`, `./gradlew :security:bootRun`, `./gradlew :mkopo.light:bootRun`, `./gradlew :notifications:bootRun`, then `./gradlew :gateway:bootRun`.

Run all checks with `./gradlew test`.

## Authentication and roles

`POST /security/auth/register` is public and always creates an ACTIVE `CUSTOMER`; it does not accept a role. `POST /security/auth/login` verifies BCrypt passwords and returns a 30-minute HMAC-signed Bearer JWT. Admin user CRUD remains `/security/users/**` and requires `ROLE_ADMIN`.

```bash
curl -s http://localhost:9000/security/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"customer@example.test","password":"password"}'

curl http://localhost:9000/mkopo/products \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

The gateway, security, lending, and notification services independently validate tokens. Product, fee, tenure, limit, and repayment administration require `ADMIN` or `LOAN_OFFICER`; notification management requires `ADMIN`. Customer loan submission derives the profile from the JWT subject. Approval, rejection, and cancellation actor IDs are derived from the JWT and cannot be supplied in request bodies.

Security-service exposes `/security/internal/**` only to calls carrying `Authorization: Bearer $INTERNAL_SERVICE_TOKEN`. Lending and notifications attach it through Feign to retrieve the minimum security data needed for lifecycle operations and notification contact lookup. Keep the security service off public networks or block `/security/internal/**` at the perimeter.

## Development data

Development scripts are deliberately not Flyway migrations:

```bash
mysql -u lending_user -p mkopo_security_db < db/dev/security.sql
mysql -u lending_user -p mkopo_lending_db < mkopo.light/src/main/resources/seed.sql
mysql -u lending_user -p mkopo_notifications_db < db/dev/notifications.sql
```

Run them after Flyway has created the schema, in that order. They are idempotent and use linked `customer-001` IDs. Seed users are `admin@example.test`, `officer@example.test`, and `customer@example.test`; each has password `password` stored as a BCrypt hash. These credentials are development-only.

## Documentation

- [API reference](docs/API_REFERENCE.md)
- [Feature and operational status](docs/FEATURES.md)
- [Loan lifecycle](docs/LOAN_LIFECYCLE.md)
- [Project summary](PROJECT_SUMMARY.md)
