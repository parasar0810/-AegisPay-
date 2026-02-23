# Idempotent Payment Processing System

This is a production-ready, idempotent payment processing system built with Java 17 and Spring Boot. It guarantees that a user is charged only once for a given request, even in the face of network failures or retries.

## key Features

1.  **Idempotency**: Uses an `Idempotency-Key` header to deduplicate requests.
2.  **Concurrency Safety**: Database unique constraints prevent double-charging.
3.  **Resilience**: Automatic retries for transient bank failures.
4.  **Reconciliation**: Scheduled background job to recover stuck/pending payments.
5.  **Mock Bank**: Internal simulator for testing various payment outcomes.

## Tech Stack

*   Java 17
*   Spring Boot 3.2.0
*   MySQL 8.0
*   Maven

## Setup & Run

1.  **Database**: Ensure MySQL is running on `localhost:3306`. Create a schema named `payment_system` (or let the app create it).
    ```sql
    CREATE DATABASE payment_system;
    ```
    Update `src/main/resources/application.properties` with your credentials if different from `root/password`.

2.  **Build**:
    ```bash
    mvn clean install
    ```

3.  **Run**:
    ```bash
    mvn spring-boot:run
    ```

## API Usage

### 1. Create Payment (Success Scenario)

**Request:**
```bash
curl -X POST http://localhost:8080/payments 
  -H "Content-Type: application/json" 
  -H "Idempotency-Key: unique-key-123" 
  -d '{"userId": 1, "amount": 100.50}'
```

**Response:**
```json
{
  "id": 1,
  "idempotencyKey": "unique-key-123",
  "userId": 1,
  "amount": 100.50,
  "status": "SUCCESS",
  "createdAt": "2023-10-27T10:00:00"
}
```

### 2. Idempotency Test (Retry with SAME Key)

Run the *exact same* command again immediately. You will receive the **same response** (status: SUCCESS) and no new payment will be created in the database.

```bash
curl -X POST http://localhost:8080/payments 
  -H "Content-Type: application/json" 
  -H "Idempotency-Key: unique-key-123" 
  -d '{"userId": 1, "amount": 100.50}'
```

### 3. Concurrent Request Simulation (Different Key)

```bash
curl -X POST http://localhost:8080/payments 
  -H "Content-Type: application/json" 
  -H "Idempotency-Key: unique-key-456" 
  -d '{"userId": 2, "amount": 50.00}'
```

### 4. Mock Bank Failure/Timeout Simulation

The internal mock bank has a ~20% failure rate and ~10% timeout rate. You can observe the logs to see retries in action:
`Bank call failed on attempt 1...`
`Bank call failed on attempt 2...`

### 5. Check Payment Status

```bash
curl -X GET http://localhost:8080/payments/1
```

### 6. Manual Bank Trigger (For Testing)

```bash
curl -X POST http://localhost:8080/bank/debit 
  -H "Content-Type: application/json" 
  -d '{"userId": 99, "amount": 500}'
```

## Database Schema

See `schema.sql` in the project root.

## Architecture

*   **Controller**: Handles HTTP requests and `Idempotency-Key` extraction.
*   **Service**:
    *   Checks DB for existing key (Idempotency).
    *   Creates PENDING payment.
    *   Calls Mock Bank (with retries).
    *   Updates final status.
*   **Repository**: standard JPA repository.
*   **Job**: `PaymentReconciliationJob` runs every minute to finalize stuck PENDING payments.
