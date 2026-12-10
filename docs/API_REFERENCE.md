# API reference

Base gateway URL: `http://localhost:9000`. All routes below are current prefixes, not the retired `/api/**` paths. The API response envelopes vary by service; Swagger is the source for field-level schemas at `/swagger-ui.html`.

## Authentication

Public routes:

- `POST /security/auth/register`: creates an ACTIVE CUSTOMER. Body: `firstName`, `lastName`, `email`, `phoneNumber`, `password`.
- `POST /security/auth/login`: body: `email`, `password`; response contains `accessToken`, `tokenType`, `expiresIn`, `userId`, and `role`.

All other gateway routes require `Authorization: Bearer <JWT>`. Login refuses unknown, inactive, suspended, or deleted users with the same credential error.

```bash
TOKEN=$(curl -s http://localhost:9000/security/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"customer@example.test","password":"password"}' | jq -r '.data.accessToken')
```

## Security routes

- `/security/users/**`: ADMIN only. Admin creates users with `firstName`, `lastName`, `email`, `phoneNumber`, `password`, and `role`.
- `/security/customer-profiles/**`: authenticated customer-profile and device-token APIs. Profile creation is an operational/admin flow; protect direct access at the network perimeter.
- `/security/internal/**`: not a public API. It needs the configured internal bearer token and supports lending/notification service lookups, including notification contact data.

## Lending routes

| Route | Role policy |
|---|---|
| `/mkopo/products/**`, `/mkopo/fees/**`, `/mkopo/tenures/**` | ADMIN or LOAN_OFFICER |
| `/mkopo/loan-limits/**`, `/mkopo/repayments/**` | ADMIN or LOAN_OFFICER |
| `POST /mkopo/loan-applications` | CUSTOMER |
| `POST /mkopo/loan-applications/{id}/approve` and `/reject` | ADMIN or LOAN_OFFICER |
| `/mkopo/loan-applications/**`, `/mkopo/loan-accounts/**`, `/mkopo/customer-statements/**`, `/mkopo/pricing/**` | authenticated |

Customer submission body has `productId`, `tenureId`, `requestedPrincipal`, `billingType`, and optional `consolidatedDueDay`. It intentionally has no `customerId`; the service resolves the customer profile from the JWT subject. Approval body is `{}`. Rejection and cancellation bodies contain only `rejectionReason` or `cancellationReason`; their actor ID is taken from the JWT.

Repayments are `POST /mkopo/repayments`; history is `GET /mkopo/repayments/loan-account/{loanAccountId}`. See Swagger for the existing individual/consolidated payment request shapes and statement endpoints.

## Notification routes

`/notifications/templates/**`, `/notifications/rules/**`, and `/notifications/logs/**` are ADMIN-only. Templates/rules configure processing of lifecycle events. Notification delivery loads a contact only through the protected internal security API and sends only when the corresponding customer consent and recipient exist.

## Service documentation

Gateway Swagger aggregation is `http://localhost:9000/swagger-ui.html`. Direct Swagger endpoints are on ports 9081, 9082, and 9083 and require the same operational network controls as direct APIs.

## Errors

Unauthenticated requests return `401`; authenticated users without an allowed role return `403`. Domain validation and lifecycle errors retain each service's existing `400`/`404` response handling.
