# API Reference Guide

## Overview

This document provides detailed API specifications for the Mkopo Lending Platform.

**Base URL:** `http://localhost:8080` (via API Gateway)

**Authentication:** Currently not implemented. Future versions will use JWT tokens.

---

## Products API

### Create Product

Creates a new loan product.

**Endpoint:** `POST /api/products`

**Request Body:**
```json
{
  "name": "Personal Loan",
  "status": "ACTIVE",
  "category": "PERSONAL",
  "minAmount": 5000.00,
  "maxAmount": 50000.00
}
```

**Response:** `201 Created`
```json
{
  "id": 1,
  "name": "Personal Loan",
  "status": "ACTIVE",
  "category": "PERSONAL",
  "minAmount": 5000.00,
  "maxAmount": 50000.00,
  "createdDate": "2026-09-18T10:30:00",
  "lastModifiedDate": "2026-09-18T10:30:00"
}
```

**Validations:**
- `name`: Required, 3-100 characters
- `status`: ACTIVE or INACTIVE
- `category`: PERSONAL, BUSINESS, EMERGENCY, PAYDAY
- `minAmount`: Must be positive
- `maxAmount`: Must be greater than minAmount

---

### Get Product by ID

**Endpoint:** `GET /api/products/{id}`

**Response:** `200 OK`
```json
{
  "id": 1,
  "name": "Personal Loan",
  "status": "ACTIVE",
  "category": "PERSONAL",
  "minAmount": 5000.00,
  "maxAmount": 50000.00,
  "createdDate": "2026-09-18T10:30:00",
  "lastModifiedDate": "2026-09-18T10:30:00"
}
```

**Error Responses:**
- `404 Not Found` - Product not found

---

### Search Products

**Endpoint:** `GET /api/products/search`

**Query Parameters:**
- `status` (optional): ACTIVE, INACTIVE
- `category` (optional): PERSONAL, BUSINESS, EMERGENCY, PAYDAY

**Example:** `GET /api/products/search?status=ACTIVE&category=PERSONAL`

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "name": "Personal Loan",
    "status": "ACTIVE",
    "category": "PERSONAL",
    "minAmount": 5000.00,
    "maxAmount": 50000.00
  }
]
```

---

## Tenures API

### Create Tenure with Fee Configuration

Creates a tenure option with associated fee configuration.

**Endpoint:** `POST /api/tenures`

**Request Body:**
```json
{
  "productId": 1,
  "repaymentStructure": "INSTALLMENT",
  "installmentCount": 6,
  "intervalValue": 1,
  "intervalUnit": "MONTHS",
  "minAmount": 5000.00,
  "maxAmount": 30000.00,
  "feeConfiguration": {
    "serviceFeeRate": 0.05,
    "isServiceFeeCapitalized": false,
    "dailyInterestRate": 0.001,
    "lateFeeAmount": 500.00,
    "lateFeeTriggerDays": 3
  }
}
```

**Field Descriptions:**
- `repaymentStructure`: BULLET (single payment) or INSTALLMENT (multiple payments)
- `installmentCount`: Number of installments (required for INSTALLMENT structure)
- `intervalUnit`: DAYS, MONTHS, YEARS
- `serviceFeeRate`: If < 1, treated as percentage; if >= 1, treated as flat fee
- `isServiceFeeCapitalized`: If true, fee added to principal; if false, deducted upfront
- `dailyInterestRate`: Daily interest rate (e.g., 0.001 = 0.1% per day)
- `lateFeeTriggerDays`: Days overdue before late fee applies

**Response:** `201 Created`
```json
{
  "id": 1,
  "productId": 1,
  "repaymentStructure": "INSTALLMENT",
  "installmentCount": 6,
  "intervalValue": 1,
  "intervalUnit": "MONTHS",
  "minAmount": 5000.00,
  "maxAmount": 30000.00,
  "feeConfiguration": {
    "id": 1,
    "serviceFeeRate": 0.05,
    "isServiceFeeCapitalized": false,
    "dailyInterestRate": 0.001,
    "lateFeeAmount": 500.00,
    "lateFeeTriggerDays": 3
  }
}
```

---

### Get Tenures for Product

**Endpoint:** `GET /api/tenures/product/{productId}`

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "productId": 1,
    "repaymentStructure": "INSTALLMENT",
    "installmentCount": 6,
    "intervalValue": 1,
    "intervalUnit": "MONTHS",
    "minAmount": 5000.00,
    "maxAmount": 30000.00
  },
  {
    "id": 2,
    "productId": 1,
    "repaymentStructure": "BULLET",
    "intervalValue": 30,
    "intervalUnit": "DAYS",
    "minAmount": 5000.00,
    "maxAmount": 20000.00
  }
]
```

---

## Loans API

### Apply for Loan

Customer applies for a new loan.

**Endpoint:** `POST /api/loans/apply`

**Request Body:**
```json
{
  "customerId": 123,
  "productId": 1,
  "tenureId": 1,
  "requestedAmount": 10000.00
}
```

**Business Rules:**
- Customer must have CUSTOMER role
- Product must be ACTIVE
- Tenure must belong to the selected product
- Amount must be within product and tenure min/max limits
- Customer must have sufficient loan limit

**Response:** `201 Created`
```json
{
  "id": 1001,
  "customerId": 123,
  "productName": "Personal Loan",
  "principalAmount": 10000.00,
  "outstandingBalance": 10000.00,
  "status": "PENDING",
  "applicationDate": "2026-09-18",
  "tenureMonths": 6
}
```

**Error Responses:**
- `400 Bad Request` - Invalid customer role, inactive product, amount out of range
- `404 Not Found` - Product or tenure not found

---

### Approve Loan

Loan officer approves a pending loan.

**Endpoint:** `PUT /api/loans/{id}/approve`

**Request Body:**
```json
{
  "approvedByUserId": 456,
  "approvalNotes": "Verified income documents"
}
```

**Business Rules:**
- Loan must be in PENDING status
- Approver must have LOAN_OFFICER role

**Response:** `200 OK`
```json
{
  "id": 1001,
  "status": "APPROVED",
  "approvedBy": 456,
  "approvedDate": "2026-09-18T14:30:00"
}
```

---

### Disburse Loan

Disburses an approved loan to customer.

**Endpoint:** `POST /api/loans/{id}/disburse`

**Request Body:**
```json
{
  "disbursedByUserId": 456,
  "disbursementDate": "2026-09-18",
  "disbursementReference": "DISB-2026-001"
}
```

**Business Rules:**
- Loan must be in APPROVED status
- System calculates disbursed amount after deducting upfront fees
- Generates installment schedule for INSTALLMENT structure
- Transitions loan to ACTIVE status
- Publishes LOAN_DISBURSED event to Kafka

**Response:** `200 OK`
```json
{
  "id": 1001,
  "status": "ACTIVE",
  "principalAmount": 10000.00,
  "disbursedAmount": 9500.00,
  "serviceFee": 500.00,
  "outstandingBalance": 10000.00,
  "dueDate": "2026-10-18",
  "installmentSchedule": [
    {
      "installmentNumber": 1,
      "dueDate": "2026-10-18",
      "principalDue": 1666.67,
      "interestDue": 300.00,
      "totalDue": 1966.67,
      "status": "PENDING"
    }
  ]
}
```

---

### Post Repayment

Records a payment against an active loan.

**Endpoint:** `POST /api/loans/{id}/repay`

**Request Body:**
```json
{
  "amount": 2000.00,
  "paymentDate": "2026-09-25",
  "paymentReference": "MPESA-ABC123"
}
```

**Payment Allocation Order (Waterfall):**
1. Late fees (if any)
2. Accrued interest
3. Principal balance

**Response:** `200 OK`
```json
{
  "loanId": 1001,
  "paymentAmount": 2000.00,
  "appliedToLateFees": 500.00,
  "appliedToInterest": 300.00,
  "appliedToPrincipal": 1200.00,
  "newOutstandingBalance": 8800.00,
  "loanStatus": "ACTIVE"
}
```

**Event Published:**
- `REPAYMENT_RECEIVED` - if loan still active
- `LOAN_CLOSED` - if outstanding balance reaches zero

---

### Get Loan Details

**Endpoint:** `GET /api/loans/{id}`

**Response:** `200 OK`
```json
{
  "id": 1001,
  "customerId": 123,
  "productName": "Personal Loan",
  "principalAmount": 10000.00,
  "disbursedAmount": 9500.00,
  "outstandingBalance": 8800.00,
  "status": "ACTIVE",
  "applicationDate": "2026-09-18",
  "approvedDate": "2026-09-18T14:30:00",
  "disbursementDate": "2026-09-18",
  "dueDate": "2026-10-18",
  "daysOverdue": 0,
  "serviceFee": 500.00,
  "totalInterestAccrued": 300.00,
  "totalLateFees": 0.00,
  "installments": [
    {
      "installmentNumber": 1,
      "dueDate": "2026-10-18",
      "principalDue": 1666.67,
      "interestDue": 300.00,
      "totalDue": 1966.67,
      "paidAmount": 0.00,
      "status": "PENDING"
    }
  ],
  "transactions": [
    {
      "type": "DISBURSEMENT",
      "amount": 10000.00,
      "transactionDate": "2026-09-18",
      "balance": 10000.00
    }
  ]
}
```

---

## Loan Limits API

### Create Loan Limit

Creates a loan limit for a customer.

**Endpoint:** `POST /api/loan-limits`

**Request Body:**
```json
{
  "customerId": 123,
  "approvedLimit": 50000.00,
  "approvedByUserId": 456,
  "expiryDate": "2027-09-18"
}
```

**Response:** `201 Created`
```json
{
  "id": 1,
  "customerId": 123,
  "approvedLimit": 50000.00,
  "availableLimit": 50000.00,
  "outstandingExposure": 0.00,
  "approvedBy": 456,
  "approvedDate": "2026-09-18",
  "expiryDate": "2027-09-18"
}
```

---

### Get Customer Loan Limit

**Endpoint:** `GET /api/loan-limits/customer/{customerId}`

**Response:** `200 OK`
```json
{
  "id": 1,
  "customerId": 123,
  "approvedLimit": 50000.00,
  "availableLimit": 40000.00,
  "outstandingExposure": 10000.00,
  "utilizationPercentage": 20.0
}
```

---

## Users API

### Create User

**Endpoint:** `POST /api/users`

**Request Body:**
```json
{
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "role": "CUSTOMER",
  "status": "ACTIVE"
}
```

**Roles:**
- `CUSTOMER` - Can apply for loans
- `LOAN_OFFICER` - Can approve/disburse loans
- `ADMIN` - Full system access

**Response:** `201 Created`
```json
{
  "id": 123,
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "role": "CUSTOMER",
  "status": "ACTIVE",
  "createdDate": "2026-09-18T10:00:00"
}
```

---

## Notifications API

### Create Notification Template

**Endpoint:** `POST /api/notifications/templates`

**Request Body:**
```json
{
  "eventType": "LOAN_DISBURSED",
  "channel": "EMAIL",
  "subject": "Your loan has been disbursed",
  "body": "Dear {{customerName}}, your loan of {{principalAmount}} has been disbursed. Due date: {{dueDate}}."
}
```

**Available Variables:**
- `{{customerName}}`
- `{{loanId}}`
- `{{productName}}`
- `{{principalAmount}}`
- `{{dueDate}}`
- `{{outstandingBalance}}`
- `{{paymentAmount}}`
- `{{approverName}}`

**Channels:**
- `EMAIL`
- `SMS`
- `PUSH`

**Response:** `201 Created`

---

### Create Notification Rule

Defines when and how to send notifications.

**Endpoint:** `POST /api/notifications/rules`

**Request Body:**
```json
{
  "eventType": "LOAN_DISBURSED",
  "channel": "EMAIL",
  "isActive": true,
  "productId": null,
  "customerSegment": null
}
```

**Response:** `201 Created`

---

### Get Notification Logs for Loan

**Endpoint:** `GET /api/notifications/logs/loan/{loanId}`

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "loanId": 1001,
    "customerId": 123,
    "eventType": "LOAN_DISBURSED",
    "channel": "EMAIL",
    "status": "SENT",
    "sentAt": "2026-09-18T15:00:00"
  },
  {
    "id": 2,
    "loanId": 1001,
    "customerId": 123,
    "eventType": "DUE_REMINDER",
    "channel": "SMS",
    "status": "FAILED",
    "failureReason": "Invalid phone number",
    "attemptedAt": "2026-09-21T08:00:00"
  }
]
```

---

## Kafka Events

### Event Types Published by mkopo.light

| Event Type | Trigger | Payload |
|------------|---------|---------|
| `LOAN_CREATED` | Loan application submitted | loanId, customerId, productName, principalAmount |
| `LOAN_APPROVED` | Loan approved by officer | loanId, customerId, approvedByUserId |
| `LOAN_DISBURSED` | Loan disbursed to customer | loanId, customerId, principalAmount, dueDate |
| `LOAN_CANCELLED` | Loan cancelled | loanId, customerId |
| `REPAYMENT_RECEIVED` | Payment posted | loanId, customerId, paymentAmount, outstandingBalance |
| `LOAN_CLOSED` | Loan fully repaid | loanId, customerId |
| `LOAN_OVERDUE` | Loan past due date | loanId, customerId, daysOverdue, outstandingBalance |
| `LOAN_WRITTEN_OFF` | Loan written off (90+ days overdue) | loanId, customerId, outstandingBalance |
| `DUE_REMINDER` | 3 days before due date | loanId, customerId, dueDate, outstandingBalance |

---

## Error Responses

All endpoints follow a standard error response format:

```json
{
  "timestamp": "2026-09-18T15:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Requested amount exceeds product maximum",
  "path": "/api/loans/apply"
}
```

**Common HTTP Status Codes:**
- `200 OK` - Successful request
- `201 Created` - Resource created successfully
- `400 Bad Request` - Validation error or business rule violation
- `404 Not Found` - Resource not found
- `500 Internal Server Error` - Unexpected server error
