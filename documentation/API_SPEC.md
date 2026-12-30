# demoApp API Specification

## Conventions

demoApp is a mock of an agentic checkout: create a session, issue a checkout mandate, pay, then look up the transaction. No money moves and data lives in memory only.

- **Base URL:** `http://localhost:8080`, with commerce endpoints under `/commerce/v1`
- **Format:** JSON requests and responses, except where the legacy endpoint says otherwise
- **Authentication:** none. `agentId` is self-reported.
- **Strict JSON:** unknown and duplicate fields are rejected

## Commerce endpoints

| Method and path | Purpose | Success | Errors |
| --- | --- | --- | --- |
| `POST /checkout-sessions` | Create a session | 201 | 400 |
| `GET /checkout-sessions/{checkoutSessionId}` | Fetch a session | 200 | 404 |
| `POST /checkout-mandates` | Lock in the session total | 201 | 400, 404, 409 |
| `POST /payment-mandates` | Pay against a mandate | 201 | 400, 403, 404, 409, 422 |
| `GET /transactions/{transactionId}` | Fetch a result | 200 | 404 |

### Create a checkout session

```json
{
  "lineItems": [
    { "itemId": "sku-1", "title": "Espresso Grinder", "quantity": 1, "unitPrice": 120.00 }
  ],
  "buyer": { "fullName": "Jane Doe", "email": "jane.doe@example.com" },
  "currency": "USD"
}
```

- `lineItems`: at least one, none null
- `itemId`, `title`, `buyer.fullName`, `currency`: required, not blank
- `quantity`: integer, at least 1
- `unitPrice`: required, greater than 0
- `buyer.email`: required, valid email

The response returns the request fields plus `id`, `subtotal`, `total` and `status` (`OPEN` or `MANDATE_ISSUED`).

### Issue a checkout mandate

```json
{ "checkoutSessionId": "checkout_<uuid>", "agentId": "agent-123" }
```

Both fields are required. The response has `id`, `checkoutSessionId`, `agentId`, `authorizedAmount`, `currency` and `issuedAt`. A session gets one mandate; a second request returns 409.

### Pay against a mandate

The `Idempotency-Key` header is required.

```json
{
  "checkoutMandateId": "checkout-mandate_<uuid>",
  "agentId": "agent-123",
  "paymentInstrumentRef": "instrument-abc"
}
```

All three fields are required. The amount comes from the mandate. Response:

```json
{
  "transactionId": "txn_<uuid>",
  "paymentMandateId": "payment-mandate_<uuid>",
  "status": "APPROVED",
  "amount": 120.00,
  "currency": "USD",
  "processedAt": "2026-12-30T22:00:00Z"
}
```

- **Declines:** `status` is `DECLINED`, with a `reason`, if the instrument starts with `decline-` or the amount is over 5,000. The HTTP status is still 201.
- **Agent check:** `agentId` must match the mandate's, or the request gets 403.
- **Single use:** an approved mandate cannot be paid again (409). A declined one can be retried with a new key.
- **Idempotency:** keys are scoped to the `agentId`. The same key and body return the saved result. A different body, or a blank key, gets 422. A request still in progress gets 409.

## Legacy demoAPI

This older endpoint validates a user request and echoes its IDs. It is not part of the commerce flow.

| Method and path | Content types | Success |
| --- | --- | --- |
| `POST /demoAPI/v1/request` | JSON, XML, form URL-encoded | 200 |
| `POST /demoAPI/v2/request` | JSON | 200 |

```json
{
  "messageId": "12345",
  "user": { "firstName": "Jane", "lastName": "Doe", "userId": "01" }
}
```

All fields are required. Form requests send `messageId`, `firstName`, `lastName` and `userId` as flat fields. The response is `{ "messageId": "12345", "userId": "01" }`.

## Errors

Errors share one shape. `validationErrors` and `errorDetail` appear only when relevant.

```json
{
  "errorCode": "400",
  "errorDescription": "Bad Request",
  "errorMessage": "Fix all errors in request before retrying",
  "validationErrors": [
    { "field": "currency", "errorMessage": "currency is a required field and cannot be blank" }
  ]
}
```

| Status | When |
| --- | --- |
| 400 | Failed validation, unreadable body or missing `Idempotency-Key` |
| 403 | Paying agent does not match the mandate |
| 404 | Unknown session, mandate or transaction ID |
| 409 | Session already has a mandate, mandate already used or same key still in progress |
| 422 | Idempotency key reused with a different body, or blank |
| 500 | Anything unhandled, including a wrong method or content type; `errorDetail` is omitted, and the exception is logged on the server |
