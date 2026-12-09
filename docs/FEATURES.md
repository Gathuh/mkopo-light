# Feature Documentation

## Complete Feature List

### Core Lending Features (mkopo.light)

#### 1. Product Management ✅
- Create loan products with min/max amounts
- Product categories: PERSONAL, BUSINESS, EMERGENCY, PAYDAY
- Product status management (ACTIVE, INACTIVE, DELETED)
- Search products by status and category
- Soft delete support

#### 2. Tenure Configuration ✅
- Flexible repayment structures: BULLET (single payment) or INSTALLMENT (multiple payments)
- Configurable intervals: DAYS, MONTHS, YEARS
- Tenure-specific min/max amounts
- Multiple tenures per product
- Reusable tenure templates

#### 3. Fee Engine ✅
**Service Fees:**
- Percentage-based fees (e.g., 5% of principal)
- Flat fees (e.g., fixed 500 amount)
- Capitalized (added to balance) or Upfront (deducted from disbursement)

**Interest Calculation:**
- Daily interest accrual
- Configurable daily rate
- Compounds on outstanding balance
- Applied automatically by daily sweep

**Late Fees:**
- Configurable late fee amount
- Trigger threshold (days overdue before fee applies)
- Applied once when threshold reached
- Optional daily recurring late fees

**Fee Snapshotting:**
- Fee configuration captured at disbursement
- Immutable once loan is disbursed
- Prevents retroactive fee changes

#### 4. Loan Lifecycle Management ✅

**Loan States:**
```
PENDING → APPROVED → ACTIVE → OVERDUE → CLOSED
           ↓                      ↓
       CANCELLED              WRITTEN_OFF
```

**State Descriptions:**
- **PENDING**: Initial application state
- **APPROVED**: Approved by loan officer, awaiting disbursement
- **ACTIVE**: Disbursed and being repaid
- **OVERDUE**: Past due date with outstanding balance
- **CLOSED**: Fully repaid
- **CANCELLED**: Cancelled before disbursement
- **WRITTEN_OFF**: 90+ days overdue (terminal state)

**Operations:**
- Apply for loan with validation
- Approve loan (loan officer only)
- Disburse loan with fee calculation
- Cancel loan (before disbursement only)

#### 5. Disbursement Processing ✅
- Calculates disbursed amount (principal minus upfront fees)
- Generates installment schedule for INSTALLMENT loans
- Creates disbursement transaction record
- Increases customer loan exposure
- Publishes LOAN_DISBURSED event
- Validates loan officer role

**Installment Generation:**
- Equal principal split across installments
- Interest calculated per installment period
- Due dates calculated based on interval
- Installment status tracking (PENDING, PARTIAL, PAID, OVERDUE)

#### 6. Repayment Processing ✅

**Waterfall Allocation:**
Payments applied in strict order:
1. Late fees (if any)
2. Accrued interest
3. Principal balance

**Installment Updates:**
- Allocates payment to installments in due order
- Updates installment status (PENDING → PARTIAL → PAID)
- Tracks paid amount per installment
- Creates transaction record for audit trail

**Loan Closure:**
- Automatically closes loan when balance reaches zero
- Decreases customer exposure
- Publishes LOAN_CLOSED event

**Overpayment Handling:**
- Allows payments exceeding outstanding balance
- Excess amount reduces principal further
- No refund mechanism (excess is credit toward loan)

#### 7. Customer Loan Limits ✅
- Approved limit per customer
- Available limit (approved - outstanding exposure)
- Exposure tracking across all active loans
- Validation during loan application
- Increase exposure on disbursement
- Decrease exposure on full repayment
- Utilization percentage calculation

#### 8. Daily Sweep Automation ✅

**Runs daily at midnight** via `@Scheduled` cron job:

**1. Detect Overdue Loans:**
- Checks all ACTIVE loans past due date
- Transitions to OVERDUE status
- Calculates days overdue
- Publishes LOAN_OVERDUE event

**2. Apply Late Fees:**
- Only after trigger threshold (e.g., 3 days)
- Adds late fee to outstanding balance
- Creates FEE_APPLIED transaction
- Idempotent (one fee per day max)

**3. Accrue Daily Interest:**
- Calculates interest on outstanding balance
- Adds to loan balance
- Creates INTEREST_ACCRUAL transaction
- Runs for all ACTIVE and OVERDUE loans
- Idempotent per day

**4. Mark Overdue Installments:**
- Updates installment status to OVERDUE
- Applies to PENDING and PARTIAL installments
- Past their due date

**5. Write Off Loans:**
- Loans 90+ days overdue
- Transitions to WRITTEN_OFF (terminal state)
- Publishes LOAN_WRITTEN_OFF event
- Exposure remains on customer record

**6. Send Due Reminders:**
- 3 days before due date
- Publishes DUE_REMINDER event
- Notification service handles delivery

**Idempotency:**
- All operations are date-keyed
- Prevents duplicate processing
- Safe to run multiple times per day

#### 9. Transaction Audit Trail ✅
Every balance change is recorded:
- **DISBURSEMENT**: Initial loan disbursement
- **REPAYMENT**: Customer payment
- **FEE_APPLIED**: Late fee added
- **INTEREST_ACCRUAL**: Daily interest added

**Transaction Details:**
- Transaction type
- Amount
- Transaction date
- Running balance after transaction
- Optional reference (payment reference, disbursement reference)

#### 10. Loan Calculator ✅
- Calculate installment schedules
- Due date calculation
- Interest calculation (daily/monthly)
- Days overdue tracking
- Payment allocation simulation

---

### Notification System (notifications service)

#### 1. Multi-Channel Delivery ✅
**Email Channel:**
- JavaMailSender integration
- SMTP configuration
- HTML email support
- Attachment support (future)

**SMS Channel:**
- Mock implementation (logs to console)
- Ready for real gateway integration (Twilio, Africa's Talking, etc.)
- Phone number validation

**Push Notification Channel:**
- Firebase FCM integration
- Device token management
- Rich notification support
- Badge count support

#### 2. Template Engine ✅
**Features:**
- Simple {{variable}} replacement
- Subject and body templates
- Per-event and per-channel templates
- Template versioning ready

**Available Variables:**
- `{{customerName}}`
- `{{loanId}}`
- `{{productName}}`
- `{{principalAmount}}`
- `{{dueDate}}`
- `{{outstandingBalance}}`
- `{{paymentAmount}}`
- `{{approverName}}`

**Example Template:**
```
Subject: Your loan has been disbursed
Body: Dear {{customerName}}, your {{productName}} loan of {{principalAmount}} 
has been disbursed successfully. Your due date is {{dueDate}}.
```

#### 3. Notification Rules ✅
- Event-based routing (which channels for which events)
- Optional product scoping (send only for specific products)
- Optional customer segment scoping (VIP, Regular, etc.)
- Enable/disable per rule
- Priority support (future)

**Example Rule:**
```json
{
  "eventType": "LOAN_DISBURSED",
  "channel": "EMAIL",
  "isActive": true,
  "productId": null,
  "customerSegment": "VIP"
}
```

#### 4. Notification Logs ✅
**Full Audit Trail:**
- Notification ID
- Loan ID and Customer ID
- Event type
- Channel used
- Status (PENDING, SENT, FAILED, SKIPPED)
- Failure reason (if failed)
- Sent timestamp
- Attempted timestamp

**Query Capabilities:**
- Get logs by loan
- Get logs by customer
- Get all logs (admin view)
- Filter by status, event type, channel

#### 5. Kafka Integration ✅
**Consumer:**
- Listens to `loan-events` topic
- Deserializes LoanEventMessage
- Resilient error handling (swallows exceptions)
- No blocking on notification failures

**Event Types Consumed:**
- LOAN_CREATED
- LOAN_APPROVED
- LOAN_DISBURSED
- LOAN_CANCELLED
- REPAYMENT_RECEIVED
- LOAN_CLOSED
- LOAN_OVERDUE
- LOAN_WRITTEN_OFF
- DUE_REMINDER

#### 6. Failure Handling ✅
- Failed notifications logged with reason
- Non-blocking (does not stop loan operations)
- Retry mechanism ready (future enhancement)
- Dead letter queue support ready

---

### User Management (security service)

#### 1. User CRUD ✅
- Create users with email uniqueness validation
- Update user details (name, role, status)
- Soft delete (marks as deleted without removal)
- Get user by ID
- List all users (excludes deleted)

#### 2. Role-Based Access ✅
**Roles:**
- **CUSTOMER**: Can apply for loans, view own loans
- **LOAN_OFFICER**: Can approve/disburse loans, manage customers
- **ADMIN**: Full system access, manage products, users

**Role Validation:**
- Enforced during loan operations
- Customer role required for loan applications
- Loan officer role required for approvals/disbursements

#### 3. User Status Management ✅
**Statuses:**
- **ACTIVE**: Normal user state
- **INACTIVE**: Temporarily disabled
- **SUSPENDED**: Account suspended (compliance/risk)
- **DELETED**: Soft deleted

#### 4. Feign Client Integration ✅
- UserClient exposed to mkopo.light
- Fallback with ServiceUnavailableException
- Used for role validation during loan operations

---

### Infrastructure & Cross-Cutting

#### 1. Service Discovery ✅
- Eureka Server on port 8761
- All services register on startup
- Load balancing support
- Health check monitoring

#### 2. API Gateway ✅
- Single entry point (port 8080)
- Routes to all microservices
- OpenAPI documentation aggregation
- CORS configuration
- Request/response logging ready

**Routes:**
- `/api/products/**` → mkopo.light
- `/api/tenures/**` → mkopo.light
- `/api/loans/**` → mkopo.light
- `/api/loan-limits/**` → mkopo.light
- `/api/users/**` → security
- `/api/notifications/**` → notifications

#### 3. Exception Handling ✅
**Custom Exceptions:**
- `ProductNotFoundException`
- `TenureNotFoundException`
- `LoanNotFoundException`
- `InvalidLoanStateException`
- `InsufficientLoanLimitException`
- `InvalidUserRoleException`
- `UserNotFoundException`
- `ServiceUnavailableException`
- `TemplateNotFoundException`

**Global Exception Handler:**
- Consistent error response format
- HTTP status code mapping
- Timestamp and path tracking
- Error message localization ready

**Response Format:**
```json
{
  "timestamp": "2026-09-18T15:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Requested amount exceeds product maximum",
  "path": "/api/loans/apply"
}
```

#### 4. Database Management ✅
- **Three separate databases:**
  - `mkopo_lending_db` (mkopo.light)
  - `mkopo_security_db` (security)
  - `mkopo_notifications_db` (notifications)

- **JPA/Hibernate ORM**
- **Schema auto-generation**
- **Flyway migration ready**
- **Connection pooling**
- **Transaction management**

#### 5. Kafka Event Bus ✅
- Single topic: `loan-events`
- Partition key: loanId (ensures ordering per loan)
- Producer: mkopo.light service
- Consumer: notifications service
- JSON serialization
- Async publishing (non-blocking)

#### 6. OpenAPI Documentation ✅
- Springdoc OpenAPI integration
- All controllers annotated
- Swagger UI available per service
- API descriptions and examples
- Request/response schemas
- Error response documentation

**Access Points:**
- Gateway: http://localhost:8080/swagger-ui.html
- mkopo.light: http://localhost:8082/swagger-ui.html
- Notifications: http://localhost:8083/swagger-ui.html
- Security: http://localhost:8081/swagger-ui.html

#### 7. Validation ✅
- Jakarta Bean Validation
- Request DTO validation
- Custom validators ready
- Field-level constraints
- Error message customization

**Common Validations:**
- @NotNull, @NotBlank
- @Email
- @Positive, @PositiveOrZero
- @Size(min, max)
- @Pattern (regex)
- Custom business validations in services

#### 8. Logging ✅
- SLF4J with Logback
- Structured logging ready
- Log levels configured per package
- Request/response logging
- Kafka event logging
- Error stack traces

#### 9. Docker Compose Infrastructure ✅
**Services Included:**
- MySQL (port 3306)
- Apache Kafka (port 9092)
- Zookeeper (port 2181)

**Configuration:**
- Volume persistence
- Network isolation
- Environment variable configuration
- Health checks

#### 10. Seed Data ✅
**Included in seed.sql:**
- Sample products (Personal Loan, Business Loan, Emergency Loan)
- Tenures with fee configurations
- Sample customers with loan limits
- Sample loans in various states (ACTIVE, OVERDUE, CLOSED)

**Features:**
- Idempotent script (can run multiple times)
- Realistic test data
- Covers all loan states
- Ready for demo/testing

---

## Testing Coverage

### Unit Tests ✅ (Partial)

**mkopo.light:**
- LoanEntityTransitionTest (2 tests)
- FeeEngineServiceImplTest (3 tests)
- LoanSweepSchedulerTest (4 tests)

**notifications:**
- LoanEventConsumerTest (2 tests)

**Total: 11 unit tests**

### What's Tested:
✅ Loan state transitions  
✅ Fee calculations (service fee, daily accrual)  
✅ Daily sweep operations (overdue detection, late fees, reminders, write-offs)  
✅ Kafka event consumer resilience  

### What Needs More Tests:
⚠️ Product service  
⚠️ Tenure service  
⚠️ Loan service (apply, approve, cancel)  
⚠️ Disbursement service  
⚠️ Repayment service  
⚠️ Notification service (template resolution, channel dispatch)  
⚠️ User service  

---

## Security Considerations

### Current Implementation:
✅ Role-based access control (CUSTOMER, LOAN_OFFICER, ADMIN)  
✅ User status management (ACTIVE, INACTIVE, SUSPENDED)  
✅ Soft delete for data retention  

### Missing (Future Enhancements):
❌ JWT authentication  
❌ OAuth2 integration  
❌ Password hashing (BCrypt)  
❌ Login/logout endpoints  
❌ Session management  
❌ API rate limiting  
❌ Audit logging for sensitive operations  

---

## Performance Optimizations

### Implemented:
✅ Database indexing on foreign keys  
✅ Batch installment generation  
✅ Asynchronous Kafka publishing  
✅ Connection pooling  

### Future Enhancements:
- Caching (Redis) for products, tenures
- Pagination for large result sets
- Database query optimization
- Async notification delivery
- Rate limiting per customer

---

## Deployment Readiness

### Production-Ready Features:
✅ Health check endpoints (Actuator)  
✅ Graceful shutdown  
✅ Environment-based configuration  
✅ Centralized logging  
✅ Service discovery  
✅ API gateway  

### Needs Configuration:
⚠️ Production database credentials  
⚠️ SMTP server for emails  
⚠️ SMS gateway API keys  
⚠️ Firebase FCM credentials  
⚠️ Kafka cluster configuration  
⚠️ SSL/TLS certificates  

---

## API Summary

| Service | Endpoints | Description |
|---------|-----------|-------------|
| **Products** | 7 | Create, update, delete, search products |
| **Tenures** | 6 | Manage tenure configurations |
| **Loans** | 10 | Full loan lifecycle management |
| **Loan Limits** | 3 | Customer credit limit management |
| **Users** | 5 | User CRUD operations |
| **Notifications** | 11 | Template, rule, and log management |
| **Total** | **42 endpoints** | Fully documented via OpenAPI |

---

## Event-Driven Architecture

### Event Flow:
```
mkopo.light (Producer)
    ↓
Kafka Topic: loan-events
    ↓
notifications (Consumer)
    ↓
Email / SMS / Push
```

### Event Types (9):
1. LOAN_CREATED
2. LOAN_APPROVED
3. LOAN_DISBURSED
4. LOAN_CANCELLED
5. REPAYMENT_RECEIVED
6. LOAN_CLOSED
7. LOAN_OVERDUE
8. LOAN_WRITTEN_OFF
9. DUE_REMINDER

### Benefits:
✅ Loose coupling between services  
✅ Async processing  
✅ Scalability (add more consumers)  
✅ Resilience (notification failures don't block loans)  
✅ Audit trail  

---

## Business Rules Summary

### Loan Application:
- Customer must have CUSTOMER role
- Product must be ACTIVE
- Amount within product and tenure limits
- Customer must have sufficient loan limit

### Loan Approval:
- Loan must be in PENDING state
- Approver must have LOAN_OFFICER role

### Loan Disbursement:
- Loan must be in APPROVED state
- Fee configuration snapshotted (immutable)
- Installment schedule generated
- Customer exposure increased

### Repayment:
- Waterfall allocation (late fees → interest → principal)
- Installments updated in due order
- Loan closes when balance reaches zero
- Customer exposure decreased on closure

### Overdue Processing:
- Detected daily at midnight
- Late fees applied after trigger threshold
- Interest accrues daily
- Write-off after 90 days

### Cancellation:
- Only in PENDING or APPROVED states
- Cannot cancel after disbursement

---

## Technology Stack

| Layer | Technology |
|-------|------------|
| **Language** | Java 21 |
| **Framework** | Spring Boot 4.1.1 |
| **Microservices** | Spring Cloud 2025.1.3 |
| **Service Discovery** | Netflix Eureka |
| **API Gateway** | Spring Cloud Gateway |
| **Database** | MySQL 8.0 |
| **ORM** | JPA/Hibernate |
| **Messaging** | Apache Kafka |
| **API Docs** | Springdoc OpenAPI 2.8.9 |
| **Build Tool** | Gradle 8.x |
| **Validation** | Jakarta Bean Validation |
| **HTTP Client** | Spring Cloud OpenFeign |
| **Email** | JavaMailSender |
| **Push Notifications** | Firebase FCM |
| **Containerization** | Docker Compose |

---

## Project Structure

```
lendingAPP/
├── discovery/              # Eureka server
├── gateway/                # API Gateway
├── security/               # User management service
├── mkopo.light/            # Core lending service
│   ├── product/            # Product management
│   ├── tenure/             # Tenure configuration
│   ├── loan/               # Loan lifecycle
│   │   ├── loanmanagement/ # Application, approval, cancellation
│   │   ├── disbursement/   # Disbursement processing
│   │   ├── repayment/      # Repayment processing
│   │   ├── feeengine/      # Fee calculations
│   │   ├── calculator/     # Loan calculations
│   │   ├── installment/    # Installment management
│   │   ├── transaction/    # Transaction audit trail
│   │   ├── limit/          # Loan limit management
│   │   ├── scheduler/      # Daily sweep automation
│   │   └── events/         # Kafka event publisher
│   └── fees/               # Fee configuration
├── notifications/          # Notification service
│   ├── domain/             # Entities (Template, Rule, Log)
│   ├── channels/           # Email, SMS, Push channels
│   ├── kafka/              # Kafka consumer
│   ├── service/            # Notification orchestration
│   └── controller/         # REST API
├── docker/                 # Docker configurations
├── db/schema/              # Database schemas
└── docs/                   # Documentation
    ├── API_REFERENCE.md    # Detailed API docs
    ├── LOAN_LIFECYCLE.md   # Lifecycle documentation
    └── FEATURES.md         # This file
```
