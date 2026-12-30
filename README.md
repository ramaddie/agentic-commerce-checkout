# demoApp

## Agentic Commerce (mock)

I built this to understand how agentic commerce could work between services, specifically how a merchant
and a payment provider would handle a transaction that an agent initiates. It walks through that flow in a
small Spring Boot API: checkout session, Checkout Mandate, Payment Mandate and transaction result.

It explores what an agentic-commerce transaction API might look like, shaped loosely after Google's
[Universal Commerce Protocol (UCP)](https://ucp.dev/) checkout flow handing off to the
[Agent Payments Protocol (AP2)](https://ap2-protocol.org/) mandate pattern (Checkout Mandate ->
Payment Mandate -> transaction result).

**This is a simplified mock, not a spec-compliant implementation.** Mandates are plain in-memory
DTOs, not signed Verifiable Credentials — there is no cryptographic signing/verification, no real
payment instrument or processor, and no OAuth identity linking. State is in-memory only and does
not survive a restart. Do not route real payment data through it.

### 1. Create a checkout session

`POST http://localhost:8080/commerce/v1/checkout-sessions`

    curl --location --request POST 'http://localhost:8080/commerce/v1/checkout-sessions' \
    --header 'Content-Type: application/json' \
    --data-raw '{
      "lineItems": [
        { "itemId": "sku-1", "title": "Espresso Grinder", "quantity": 1, "unitPrice": 120.00 }
      ],
      "buyer": { "fullName": "Jane Doe", "email": "jane.doe@example.com" },
      "currency": "USD"
    }'

Returns the created `CheckoutSession` (id, computed `subtotal`/`total`, `status: OPEN`).

### 2. Issue a Checkout Mandate against that session

`POST http://localhost:8080/commerce/v1/checkout-mandates`

    curl --location --request POST 'http://localhost:8080/commerce/v1/checkout-mandates' \
    --header 'Content-Type: application/json' \
    --data-raw '{
      "checkoutSessionId": "<id from step 1>",
      "agentId": "agent-123"
    }'

Locks in the session's total as `authorizedAmount`. A second mandate against the same session
returns `409 Conflict`.

### 3. Issue a Payment Mandate and process the transaction

`POST http://localhost:8080/commerce/v1/payment-mandates`

    curl --location --request POST 'http://localhost:8080/commerce/v1/payment-mandates' \
    --header 'Content-Type: application/json' \
    --data-raw '{
      "checkoutMandateId": "<id from step 2>",
      "agentId": "agent-123",
      "paymentInstrumentRef": "instrument-abc"
    }'

Returns a `TransactionResult` with `status: APPROVED` or `DECLINED`. The mock decline rules,
useful for demoing both outcomes deterministically:
- `paymentInstrumentRef` starting with `decline-` always declines
- amounts over `5000.00` always decline

### 4. Look up a transaction later

`GET http://localhost:8080/commerce/v1/transactions/{transactionId}`

### Validation and errors

Request validation reuses the same `jakarta.validation` annotations and `ErrorResponse`/
`ValidationError` shape as the `/demoAPI` endpoints above (e.g. a missing `buyer` or empty
`lineItems` returns `400` with a `validationErrors` list). Unknown checkout session/mandate/
transaction ids return `404`; issuing a second mandate against an already-mandated session
returns `409`.

<p align="right">(<a href="#top">back to top</a>)</p>

## Request handling demo

### Built With

This application was built using the Spring Framework and Spring Boot. It creates a simple web servlet with a REST api endpoint to call

* [Spring](https://spring.io/)

### Building the code

You should have your local environment set to run and build projects using Maven and Java.
* maven build jar
  ```sh
  mvn clean install
  ```

### Running the code

Once you have built the project, you should have a runnable jar in a /target folder.

The app runs on Spring Boot 4.1.1 (Spring Framework 7) and requires Java 17 or later.

* run jar with Java
   ```sh
   java -jar target/demoApp-0.0.1-SNAPSHOT.jar
   ```

<!-- USAGE EXAMPLES -->
## Usage

Basic REST interface that can handle JSON, XML or x-www-form-urlencoded requests, runs validation, and returns a response

### Request XML

`POST http://localhost:8080/demoAPI/v1/request`

    curl --location --request POST 'http://localhost:8080/demoAPI/v1/request' \
    --header 'Content-Type: application/xml' \
    --data-raw '<userRequest>
      <messageId>12345</messageId>
        <user>
          <firstName>Jane</firstName>
          <lastName>Doe</lastName>
          <userId>01</userId>
      </user>
    </userRequest>'

### Request JSON

`POST http://localhost:8080/demoAPI/v1/request`

    curl --location --request POST 'http://localhost:8080/demoAPI/v1/request' \
    --header 'Content-Type: application/json' \
    --data-raw '{
      "messageId" : "12345",
      "user" : {
        "firstName" : "Jane",
        "lastName" : "Doe",
        "userId" : "01"
      }
    }'

### Request x-www-formurl-encoded

`POST http://localhost:8080/demoAPI/v1/request`

    curl --location --request POST 'http://localhost:8080/demoAPI/v1/request' \
      --header 'Content-Type: application/x-www-form-urlencoded' \
      --data-urlencode 'messageId=12345' \
      --data-urlencode 'firstName=Jane' \
      --data-urlencode 'lastName=Doe' \
      --data-urlencode 'userId=01'

### Request String custom deserializer parses string and converts to UserRequest Object

`POST http://localhost:8080/demoAPI/v2/request`

    curl --location --request POST 'http://localhost:8080/demoAPI/v2/request' \
    --header 'Content-Type: application/json' \
    --data-raw '{
      "messageId" : "12345",
      "user" : {
        "firstName" : "Jane",
        "lastName" : "Doe",
        "userId" : "01"
      }
    }'

### 200 OK Response

    HTTP/1.1 200 OK
    Content-Type: application/json

    {"messageId": "12345", "userId": "01" }

### 400 Bad Request Response 
#### Sample when required field is missing

    HTTP/1.1 400 Bad Request
    Content-Type: application/json

    {
      "errorCode": "400",
      "errorDescription": "Bad Request",
      "errorMessage": "Fix all errors in request before retrying",
      "validationErrors": [
        {
            "errorMessage": "userId is a required field and cannot be blank",
            "field": "user.userId"
        }
      ]
    }

<p align="right">(<a href="#top">back to top</a>)</p>
