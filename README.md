# ezycollect

Spring Boot REST API for tokenized card payments with resilient
webhook delivery.

## Highlights
- **No PAN at rest** — the payment gateway abstraction returns a token;
  we persist token + last4 only.
- **Resilient webhooks** — transactional outbox + scheduled dispatcher,
  exponential backoff (1m, 5m, 30m, 2h, 6h), 4xx fast-fail, at-least-once
  delivery with `deliveryId` for consumer idempotency.
- **Multi-instance safe** — `SELECT ... FOR UPDATE SKIP LOCKED` so
  multiple app instances can share the dispatch load without coordination.
- **OpenAPI** — `openapi.yaml` at the project root + Swagger UI in runtime.

## Requirements
- Java 17
- Docker (for local Postgres)

## Run locally

```sh
docker compose up -d        # starts Postgres on :5432
./gradlew bootRun           # starts the API on :8080
```

Browse:
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- OpenAPI YAML: http://localhost:8080/v3/api-docs.yaml

## Tests

```sh
./gradlew test
```

Runs unit tests, JPA slice tests against Testcontainers Postgres, MVC slice
tests, and an end-to-end test that exercises POST /payments → webhook
delivery → retry on 5xx → fast-fail on 4xx using WireMock.

## Regenerate openapi.yaml

```sh
./gradlew bootRun &
./gradlew generateOpenApiDocs
# kill the bootRun process
```

## API quick reference

| Method | Path                | Purpose                        |
|--------|---------------------|--------------------------------|
| POST   | /payments           | Create a payment               |
| GET    | /payments/{id}      | Retrieve a payment             |
| POST   | /webhooks           | Register a webhook             |
| GET    | /webhooks           | List active webhooks (paged)   |
| GET    | /webhooks/{id}      | Retrieve a webhook             |
| PUT    | /webhooks/{id}      | Replace a webhook              |
| DELETE | /webhooks/{id}      | Soft-delete a webhook          |

## Sample requests

```sh
# Create payment
curl -X POST http://localhost:8080/payments \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Andre","lastName":"Peres","zipCode":"01310-100","cardNumber":"4111111111111111"}'

# Register webhook
curl -X POST http://localhost:8080/webhooks \
  -H 'Content-Type: application/json' \
  -d '{"url":"https://example.com/hooks/payment","events":["payment.created"]}'
```

Test cards (handled by the in-process `StubPaymentGateway`):
- `4111111111111111` — VISA, approved
- `5555555555554444` — MASTERCARD, approved
- `378282246310005`  — AMEX, approved
- `4242424242420000` — declined `insufficient_funds`
- `4242424242420001` — declined `card_expired`
- `4242424242420002` — declined `do_not_honor`

## Architecture

```
┌──────────┐  POST /payments   ┌────────────────┐
│  client  │──────────────────▶│ PaymentService │
└──────────┘                   └────┬───────────┘
                                    │ tokenize
                                    ▼
                           ┌──────────────────┐
                           │ PaymentGateway   │ (stub: deterministic)
                           └──────────────────┘
                                    │
                       same TX      ▼
                          ┌────────────────────┐
                          │ webhook_deliveries │ (outbox row per subscriber)
                          └────┬───────────────┘
                               │ @Scheduled fixedDelay
                               ▼
                       ┌──────────────────────┐
                       │ WebhookDispatcher    │ SELECT ... FOR UPDATE SKIP LOCKED
                       └────┬─────────────────┘
                            │ POST + retry/backoff
                            ▼
                       ┌──────────────────────┐
                       │ subscriber endpoint  │
                       └──────────────────────┘
```

## Security note on card data

The PAN is **never persisted**. The `PaymentGateway` abstraction tokenizes
the card; we store only the gateway token and last 4 digits. This satisfies
the original "encrypt at rest" requirement by removing the storage need
entirely — the industry-standard approach. The `cardNumber` field on
the request DTO is `WRITE_ONLY` for serialization, excluded from
`toString`, and never logged.

## Webhook delivery semantics

- **At-least-once.** Deliveries may be re-sent if a commit fails after the
  HTTP call succeeded. Consumers should treat `deliveryId` as an
  idempotency key.
- **Retry policy**:
  - 2xx → DELIVERED
  - 4xx (except 408, 429) → FAILED immediately
  - 5xx, 408, 429, network errors, timeouts → RETRYING with exponential
    backoff
  - Up to 5 attempts; after that → FAILED
- **No ordering guarantee** between distinct payments.

## Configuration

Tunable via `application.properties`:

```
webhooks.max-attempts=5
webhooks.backoff=1m,5m,30m,2h,6h
webhooks.dispatcher.batch-size=50
webhooks.dispatcher.fixed-delay=10s
webhooks.http.connect-timeout=3s
webhooks.http.read-timeout=5s
```
