# Loan lifecycle

## Application and identity

A CUSTOMER calls `POST /mkopo/loan-applications` with a JWT. The request contains product/tenure/principal/billing information only. The lending service resolves the customer profile from the token subject through the protected security internal API, then requires VERIFIED KYC, an active catalog configuration, valid pricing, and available limit before reserving exposure and creating a `SUBMITTED` application.

## Review and disbursement

An ADMIN or LOAN_OFFICER may approve or reject a submitted application. The authenticated subject, not a request-body user ID, is recorded as the approver/rejector. Approval invokes the configured disbursement flow, creates the loan account and schedule/snapshots, and emits application and disbursement lifecycle events. Rejection releases the reservation.

A CUSTOMER may cancel only an application owned by that customer's profile. Staff can cancel any pre-disbursement application. Cancellation records the authenticated actor and releases the reservation. Applications cannot be cancelled after disbursement.

## Repayments and statements

Repayment posting supports the existing account-linked and consolidated-payment request models. Allocation updates repayments, account balances, installments, charges, provider payment records, and lifecycle events within the service's transaction boundaries. Statement generation produces customer statements from the persisted account/payment data and the configured statement schedule.

## Event and notification path

Lending writes lifecycle events to its outbox, then publishes them to Kafka. Notifications maps supported events, protects processing with an inbox idempotency record, fetches a consented contact through the security internal token, resolves active rules/templates, and writes a delivery result. For consolidated statements, statement preference controls whether and how a message is sent.

## Security boundary

Lifecycle HTTP requests require a JWT at both the gateway and the direct lending port. Customer and staff actor identities come from JWT subjects. The security lookups used by the lifecycle are machine-to-machine calls carrying `INTERNAL_SERVICE_TOKEN`; end-user JWTs cannot retrieve the PII contact endpoint.

## Operational caveats

Cron schedules, Kafka availability, provider configuration, and notification credentials determine when asynchronous servicing and delivery occur. The development seeds contain catalog and limit data but do not create active loans or provider transactions, so a demo lifecycle should create applications through the API.
