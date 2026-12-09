# Loan Lifecycle Documentation

## Overview

This document describes the complete lifecycle of a loan in the Mkopo Lending Platform, from application to closure.

---

## Loan States

```
PENDING → APPROVED → ACTIVE → OVERDUE → CLOSED
           ↓                      ↓
       CANCELLED              WRITTEN_OFF
```

### State Descriptions

| State | Description | Allowed Transitions |
|-------|-------------|---------------------|
| **PENDING** | Initial state after application | → APPROVED, CANCELLED |
| **APPROVED** | Approved by loan officer, awaiting disbursement | → ACTIVE (via disbursement), CANCELLED |
| **ACTIVE** | Disbursed and being repaid | → OVERDUE, CLOSED |
| **OVERDUE** | Past due date with outstanding balance | → CLOSED, WRITTEN_OFF |
| **CLOSED** | Fully repaid | Terminal state |
| **CANCELLED** | Cancelled before disbursement | Terminal state |
| **WRITTEN_OFF** | 90+ days overdue | Terminal state |

---

## Lifecycle Stages

### 1. Application (PENDING)

**Triggered by:** Customer via `POST /api/loans/apply`

**Validations:**
- Customer must have CUSTOMER role
- Product must be ACTIVE
- Tenure must belong to selected product
- Requested amount must be within:
  - Product min/max limits
  - Tenure min/max limits
  - Customer's available loan limit
- Customer must have an active loan limit

**Actions:**
- Create loan record in PENDING state
- Link to product and tenure
- Record requested amount
- Set application date

**Event Published:** `LOAN_CREATED`

**Sample Payload:**
```json
{
  "eventType": "LOAN_CREATED",
  "loanId": 1001,
  "customerId": 123,
  "productName": "Personal Loan",
  "principalAmount": 10000.00,
  "occurredAt": "2026-09-18T10:30:00"
}
```

---

### 2. Approval (APPROVED)

**Triggered by:** Loan officer via `PUT /api/loans/{id}/approve`

**Validations:**
- Loan must be in PENDING state
- Approver must have LOAN_OFFICER role

**Actions:**
- Update loan status to APPROVED
- Record approver user ID
- Record approval timestamp
- Add approval notes (optional)

**Event Published:** `LOAN_APPROVED`

---

### 3. Disbursement (ACTIVE)

**Triggered by:** Loan officer via `POST /api/loans/{id}/disburse`

**Validations:**
- Loan must be in APPROVED state
- Disbursement date cannot be in the future

**Fee Calculations:**

1. **Service Fee:**
   - If `serviceFeeRate < 1`: Fee = Principal × Rate
   - If `serviceFeeRate >= 1`: Fee = Rate (flat fee)

2. **Disbursed Amount:**
   - If fee is NOT capitalized: `Disbursed = Principal - Service Fee`
   - If fee IS capitalized: `Disbursed = Principal` (fee added to balance)

3. **Due Date Calculation:**
   - BULLET structure: Disbursement date + tenure interval
   - INSTALLMENT structure: Disbursement date + first installment interval

**Installment Generation (for INSTALLMENT structure):**

The system generates N installments where N = `installmentCount`:

```
Per-installment principal = Total Principal / N
Per-installment interest = (Daily Rate × Days in period) × Outstanding Balance
Due Date = Disbursement Date + (Interval × Installment Number)
```

**Example:** 10,000 principal, 6 monthly installments, 0.1% daily rate

| # | Due Date | Principal | Interest | Total | Balance After |
|---|----------|-----------|----------|-------|---------------|
| 1 | 2026-10-18 | 1,666.67 | 300.00 | 1,966.67 | 8,333.33 |
| 2 | 2026-11-18 | 1,666.67 | 250.00 | 1,916.67 | 6,666.66 |
| 3 | 2026-12-18 | 1,666.67 | 200.00 | 1,866.67 | 5,000.00 |
| 4 | 2027-01-18 | 1,666.67 | 150.00 | 1,816.67 | 3,333.33 |
| 5 | 2027-02-18 | 1,666.67 | 100.00 | 1,766.67 | 1,666.66 |
| 6 | 2027-03-18 | 1,666.66 | 50.00 | 1,716.66 | 0.00 |

**Actions:**
- Snapshot fee configuration (immutable copy)
- Calculate disbursed amount
- Generate installment schedule (if applicable)
- Increase customer's loan exposure
- Create DISBURSEMENT transaction
- Update status to ACTIVE
- Record disbursement reference

**Event Published:** `LOAN_DISBURSED`

---

### 4. Repayment (ACTIVE → CLOSED)

**Triggered by:** `POST /api/loans/{id}/repay`

**Payment Allocation (Waterfall):**

Payments are applied in this order:
1. **Late Fees** (if any)
2. **Accrued Interest**
3. **Principal Balance**

**Example Allocation:**

Payment: 2,000.00
- Late fees outstanding: 500.00 → Apply 500.00
- Interest outstanding: 300.00 → Apply 300.00
- Principal outstanding: 8,800.00 → Apply 1,200.00
- New balance: 7,600.00

**Installment Updates:**

For each installment in due order:
- Update `paidAmount`
- Update status:
  - `PENDING` → `PARTIAL` (if partially paid)
  - `PARTIAL` → `PAID` (if fully paid)
  - `PENDING` → `PAID` (if fully paid in one payment)

**Actions:**
- Create REPAYMENT transaction
- Allocate payment per waterfall
- Update installment statuses
- If balance reaches zero:
  - Update loan status to CLOSED
  - Decrease customer exposure
  - Publish LOAN_CLOSED event
- Else:
  - Publish REPAYMENT_RECEIVED event

**Event Published:** `REPAYMENT_RECEIVED` or `LOAN_CLOSED`

---

### 5. Overdue Detection (ACTIVE → OVERDUE)

**Triggered by:** Daily sweep scheduler at midnight

**Detection Logic:**
```
IF loan.status == ACTIVE
   AND loan.dueDate < TODAY
   AND loan.outstandingBalance > 0
THEN
   Mark loan as OVERDUE
```

**Actions:**
- Update loan status to OVERDUE
- Calculate days overdue
- Mark overdue installments as OVERDUE

**Event Published:** `LOAN_OVERDUE`

---

### 6. Late Fee Application

**Triggered by:** Daily sweep scheduler (runs after overdue detection)

**Application Logic:**
```
IF loan.status == OVERDUE
   AND daysOverdue >= lateFeeTriggerDays
   AND no late fee applied today (idempotent check)
THEN
   Apply late fee
```

**Actions:**
- Add late fee to loan balance
- Create FEE_APPLIED transaction
- Record fee application date
- Ensure one fee per day maximum

**Example:**
- Loan is 5 days overdue
- Late fee trigger: 3 days
- Late fee amount: 500.00
- Fee is applied once when threshold reached
- Additional fees can be applied daily based on configuration

---

### 7. Daily Interest Accrual

**Triggered by:** Daily sweep scheduler

**Accrual Logic:**
```
Daily Interest = Outstanding Balance × Daily Interest Rate

IF loan.status IN (ACTIVE, OVERDUE)
   AND no interest accrued today
THEN
   Add interest to balance
```

**Actions:**
- Calculate daily interest
- Add to outstanding balance
- Create INTEREST_ACCRUAL transaction
- Ensure one accrual per day (idempotent)

**Example:**
- Outstanding balance: 10,000.00
- Daily rate: 0.001 (0.1%)
- Daily interest: 10.00
- New balance: 10,010.00

---

### 8. Write-Off (OVERDUE → WRITTEN_OFF)

**Triggered by:** Daily sweep scheduler

**Write-Off Logic:**
```
IF loan.status == OVERDUE
   AND daysOverdue >= 90
THEN
   Write off loan
```

**Actions:**
- Update loan status to WRITTEN_OFF
- Record write-off date
- Loan remains in customer exposure (not decreased)
- Terminal state - no further changes

**Event Published:** `LOAN_WRITTEN_OFF`

---

### 9. Due Reminders

**Triggered by:** Daily sweep scheduler

**Reminder Logic:**
```
IF loan.status == ACTIVE
   AND dueDate == (TODAY + 3 days)
THEN
   Send reminder
```

**Actions:**
- Publish reminder event
- Notification service sends via configured channels
- Runs daily to catch all loans due in 3 days

**Event Published:** `DUE_REMINDER`

---

## Daily Sweep Schedule

The system runs automated tasks every day at midnight:

```
00:00 - Daily Sweep Begins
  ├─ 1. Detect Overdue Loans
  ├─ 2. Apply Late Fees (after trigger threshold)
  ├─ 3. Accrue Daily Interest
  ├─ 4. Mark Overdue Installments
  ├─ 5. Write Off 90+ Day Overdue Loans
  └─ 6. Send Due Reminders (3 days before)
```

**Idempotency:** All operations are date-keyed to prevent duplicate processing.

---

## Transaction Audit Trail

Every balance change is recorded as a transaction:

| Transaction Type | Trigger | Amount Sign | Balance Impact |
|------------------|---------|-------------|----------------|
| DISBURSEMENT | Loan disbursed | + | Increases balance |
| REPAYMENT | Payment received | - | Decreases balance |
| FEE_APPLIED | Late fee added | + | Increases balance |
| INTEREST_ACCRUAL | Daily interest | + | Increases balance |

**Example Transaction Log:**

```json
[
  {
    "type": "DISBURSEMENT",
    "amount": 10000.00,
    "date": "2026-09-18",
    "balanceAfter": 10000.00
  },
  {
    "type": "REPAYMENT",
    "amount": 2000.00,
    "date": "2026-09-25",
    "balanceAfter": 8000.00
  },
  {
    "type": "INTEREST_ACCRUAL",
    "amount": 80.00,
    "date": "2026-09-26",
    "balanceAfter": 8080.00
  },
  {
    "type": "FEE_APPLIED",
    "amount": 500.00,
    "date": "2026-10-21",
    "balanceAfter": 8580.00,
    "reason": "Late fee (3 days overdue)"
  }
]
```

---

## Business Rules Summary

### Loan Creation
✅ Customer must have CUSTOMER role  
✅ Product must be ACTIVE  
✅ Amount within product/tenure limits  
✅ Customer must have sufficient loan limit  

### Loan Approval
✅ Loan must be PENDING  
✅ Approver must have LOAN_OFFICER role  

### Loan Disbursement
✅ Loan must be APPROVED  
✅ Fee configuration is snapshotted (immutable)  
✅ Installment schedule generated automatically  

### Repayment
✅ Waterfall allocation: Late fees → Interest → Principal  
✅ Installments updated in due order  
✅ Overpayment allowed  

### Overdue Processing
✅ Detected daily at midnight  
✅ Late fees applied after trigger threshold  
✅ Interest accrues daily  
✅ Write-off after 90 days  

### Cancellation
✅ Only allowed in PENDING or APPROVED states  
✅ Cannot cancel after disbursement  

---

## Integration Points

### External Systems

**Security Service (Feign Client):**
- Validates user roles during loan operations
- Retrieves user details for approval/disbursement

**Notification Service (Kafka):**
- Consumes loan events from `loan-events` topic
- Sends notifications via Email, SMS, Push

**Database:**
- MySQL with JPA/Hibernate
- Transactional operations for consistency
- Optimistic locking for concurrent updates

---

## Performance Considerations

**Daily Sweep:**
- Runs at midnight to minimize user impact
- Processes loans in batches
- Idempotent operations prevent double-processing

**Repayment Processing:**
- Single database transaction for consistency
- Installment updates use batch operations
- Event publishing is asynchronous

**Installment Generation:**
- Calculated once at disbursement
- Stored in database for fast retrieval
- No runtime recalculation needed
