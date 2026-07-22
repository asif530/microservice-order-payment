# E-Commerce Order System — Spring Microservices Architecture Plan

Event-driven architecture using Option 2: OrderService publishes an `OrderPlaced` event; all downstream services are independent subscribers that react concurrently.

---

## Architecture Diagram

```
                        ┌─────────────────────────────────────────┐
                        │              API Gateway                 │
                        │     (Spring Cloud Gateway + JWT Auth)    │
                        └──────────────────┬──────────────────────┘
                                           │
                        ┌──────────────────▼──────────────────────┐
                        │            Order Service                 │
                        │  1. Validates request                    │
                        │  2. Calls Payment Service (SYNC)         │
                        │  3. Saves order (status: CONFIRMED)      │
                        │  4. Publishes OrderPlaced event (ASYNC)  │
                        └──────────────────┬──────────────────────┘
                                           │
                                           │ publishes to
                                           ▼
                        ┌──────────────────────────────────────────┐
                        │           Apache Kafka                   │
                        │   Topic: order.placed                    │
                        │   Topic: order.cancelled                 │
                        │   Topic: payment.failed                  │
                        └────┬──────────────┬──────────┬──────────┘
                             │              │           │
               ┌─────────────▼──┐  ┌────────▼─────┐  ┌▼──────────────┐
               │ Inventory      │  │  Shipping    │  │ Notification  │
               │ Service        │  │  Service     │  │ Service       │
               │                │  │              │  │               │
               │ - Deduct stock │  │ - Create     │  │ - Send email  │
               │ - Publish      │  │   shipment   │  │ - Send SMS    │
               │   StockUpdated │  │ - Assign     │  │   (optional)  │
               └────────────────┘  │   courier    │  └───────────────┘
                                   └──────────────┘

 ┌──────────────────┐    ┌──────────────────┐    ┌──────────────────────┐
 │  Payment Service │    │  Product Service │    │  Service Discovery   │
 │                  │    │                  │    │  (Eureka Server)     │
 │  - Stripe/PayPal │    │  - Product info  │    │                      │
 │  - Charge card   │    │  - Pricing       │    │  Config Server       │
 │  - Refunds       │    │  - Categories    │    │  (Spring Cloud       │
 │  (Called SYNC    │    │  (Read-only,     │    │   Config)            │
 │   by Order Svc)  │    │   high cache)    │    └──────────────────────┘
 └──────────────────┘    └──────────────────┘

 ┌────────────────────────────────────────────────────────────────────┐
 │                     Observability Stack                            │
 │   Zipkin (Tracing)  |  Prometheus + Grafana (Metrics)             │
 └────────────────────────────────────────────────────────────────────┘
```

---

## Microservices Breakdown

### 1. API Gateway
**Responsibility:** Single entry point for all client requests. Routes traffic, enforces authentication.

| Item          | Detail                             |
|---------------|------------------------------------|
| Framework     | Spring Cloud Gateway               |
| Auth          | JWT validation via Spring Security |
| Rate Limiting | Redis-backed rate limiter          |
| Port          | 8080                               |

---

### 2. Order Service
**Responsibility:** Orchestrates the order placement flow. The only service with cross-service logic.

| Item          | Detail                                                   |
|---------------|----------------------------------------------------------|
| Framework     | Spring Boot                                              |
| Sync call     | REST to Payment Service (validates payment before event) |
| Async publish | Kafka producer → `order.placed` topic                    |
| Database      | PostgreSQL (owns orders table)                           |
| Port          | 8081                                                     |

**Order flow:**
```
POST /orders
  → validate request
  → call Payment Service (sync, fails fast if card declined)
  → persist Order (status: CONFIRMED)
  → publish OrderPlaced { orderId, userId, items, totalAmount, timestamp }
  → return 202 Accepted to client
```

---

### 3. Payment Service
**Responsibility:** Charge the customer. Called synchronously by Order Service.

| Item        | Detail                             |
|-------------|------------------------------------|
| Framework   | Spring Boot                        |
| Integration | Stripe SDK / PayPal SDK            |
| Database    | PostgreSQL (owns payments table)   |
| Exposes     | REST API (`POST /payments/charge`) |
| Port        | 8082                               |

> Called **synchronously** — this is the gate. If payment fails, no event is published, nothing else happens.

---

### 4. Inventory Service
**Responsibility:** Deduct stock when an order is placed. Re-add stock if order is cancelled.

| Item       | Detail                                   |
|------------|------------------------------------------|
| Framework  | Spring Boot                              |
| Listens to | `order.placed`, `order.cancelled` topics |
| Database   | PostgreSQL (owns inventory table)        |
| Publishes  | `stock.updated`, `stock.insufficient`    |
| Port       | 8083                                     |

**Idempotency:** Uses `orderId` as idempotency key — processing the same event twice won't double-deduct.

---

### 5. Shipping Service
**Responsibility:** Create a shipment and assign a courier when an order is confirmed.

| Item        | Detail                            |
|-------------|-----------------------------------|
| Framework   | Spring Boot                       |
| Listens to  | `order.placed` topic              |
| Integration | FedEx / DHL API (or mock for dev) |
| Database    | PostgreSQL (owns shipments table) |
| Port        | 8084                              |

---

### 6. Notification Service
**Responsibility:** Send confirmation emails (and optional SMS) to the customer.

| Item        | Detail                                                 |
|-------------|--------------------------------------------------------|
| Framework   | Spring Boot                                            |
| Listens to  | `order.placed`, `payment.failed`, `stock.insufficient` |
| Integration | SendGrid (email), Twilio (SMS, optional)               |
| Database    | None (stateless)                                       |
| Port        | 8085                                                   |

---

### 7. Product Service
**Responsibility:** Manage product catalog, pricing, and categories. Read-heavy, heavily cached.

| Item      | Detail                           |
|-----------|----------------------------------|
| Framework | Spring Boot                      |
| Database  | PostgreSQL                       |
| Cache     | Redis (product details, pricing) |
| Port      | 8086                             |

---

### 8. Service Discovery — Eureka Server
**Responsibility:** All services register here. Others discover each other by service name, not hardcoded URLs.

| Item      | Detail                      |
|-----------|-----------------------------|
| Framework | Spring Cloud Netflix Eureka |
| Port      | 8761                        |

---

### 9. Config Server
**Responsibility:** Centralized configuration for all services. No hardcoded configs in any service.

| Item      | Detail                                                |
|-----------|-------------------------------------------------------|
| Framework | Spring Cloud Config Server                            |
| Backend   | Git repository (stores `application.yml` per service) |
| Port      | 8888                                                  |

---

## Technology Stack

### Core
| Layer             | Technology                  |
|-------------------|-----------------------------|
| Language          | Java 21                     |
| Framework         | Spring Boot 3.x             |
| Build Tool        | Maven or Gradle             |
| Service Discovery | Spring Cloud Netflix Eureka |
| API Gateway       | Spring Cloud Gateway        |
| Config Management | Spring Cloud Config         |

### Messaging
| Layer           | Technology                                          |
|-----------------|-----------------------------------------------------|
| Message Broker  | Apache Kafka                                        |
| Kafka Client    | Spring Kafka                                        |
| Schema Registry | Confluent Schema Registry (Avro schemas for events) |

### Data
| Layer | Technology |
|---|---|
| Primary DB | PostgreSQL (one database per service — DB-per-service pattern) |
| ORM | Spring Data JPA + Hibernate |
| Migrations | Flyway |
| Cache | Redis (Product Service + API Gateway rate limiting) |

### Security
| Layer | Technology |
|---|---|
| Auth | JWT (stateless) |
| OAuth2 (optional) | Keycloak |
| Service-to-service | mTLS or internal network trust |

### Observability
| Layer | Technology |
|---|---|
| Distributed Tracing | Micrometer Tracing + Zipkin |
| Metrics | Micrometer + Prometheus |
| Dashboards | Grafana |
| Logging | SLF4J + Logback, aggregated via ELK Stack |

### Infrastructure
| Layer | Technology |
|---|---|
| Containerization | Docker |
| Orchestration | Kubernetes (or Docker Compose for local dev) |
| CI/CD | GitHub Actions |

---

## Event Schema

```json
// Topic: order.placed
{
  "eventId": "uuid",
  "eventType": "OrderPlaced",
  "timestamp": "2026-03-14T10:00:00Z",
  "orderId": "uuid",
  "userId": "uuid",
  "items": [
    { "productId": "uuid", "quantity": 2, "unitPrice": 49.99 }
  ],
  "totalAmount": 99.98,
  "shippingAddress": {
    "street": "123 Main St",
    "city": "New York",
    "zip": "10001"
  }
}
```

---

## Maven Dependencies (per service)

```xml
<!-- Spring Boot Base -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-web</artifactId>
</dependency>

<!-- Spring Data JPA -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<!-- PostgreSQL Driver -->
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
</dependency>

<!-- Kafka -->
<dependency>
  <groupId>org.springframework.kafka</groupId>
  <artifactId>spring-kafka</artifactId>
</dependency>

<!-- Eureka Client -->
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>

<!-- Config Client -->
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-config</artifactId>
</dependency>

<!-- Distributed Tracing -->
<dependency>
  <groupId>io.micrometer</groupId>
  <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>
<dependency>
  <groupId>io.zipkin.reporter2</groupId>
  <artifactId>zipkin-reporter-brave</artifactId>
</dependency>

<!-- Security -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>

<!-- Flyway Migrations -->
<dependency>
  <groupId>org.flywaydb</groupId>
  <artifactId>flyway-core</artifactId>
</dependency>

<!-- Validation -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-validation</artifactId>
</dependency>

<!-- Lombok -->
<dependency>
  <groupId>org.projectlombok</groupId>
  <artifactId>lombok</artifactId>
  <optional>true</optional>
</dependency>

<!-- API Gateway only -->
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-gateway</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-data-redis-reactive</artifactId>
</dependency>
```

---

## Service Dependency Map

```
Client
  └── API Gateway
        ├── Order Service
        │     ├── Payment Service (sync REST)
        │     ├── Kafka (publish order.placed)
        │     ├── PostgreSQL
        │     ├── Eureka Client
        │     └── Config Client
        │
        ├── Product Service
        │     ├── PostgreSQL
        │     ├── Redis
        │     ├── Eureka Client
        │     └── Config Client
        │
        └── [other read endpoints]

Kafka (order.placed topic)
  ├── Inventory Service
  │     ├── PostgreSQL
  │     ├── Eureka Client
  │     └── Config Client
  │
  ├── Shipping Service
  │     ├── PostgreSQL
  │     ├── Courier API (external)
  │     ├── Eureka Client
  │     └── Config Client
  │
  └── Notification Service
        ├── SendGrid API (external)
        ├── Eureka Client
        └── Config Client

All Services
  ├── Eureka Server (register + discover)
  ├── Config Server (fetch config on startup)
  └── Zipkin (push traces)
```

---

## Best Practices Applied

| Practice | How It's Applied |
|---|---|
| DB per service | Each service owns its own PostgreSQL schema — no shared tables |
| Idempotent consumers | Kafka consumers check `orderId` before processing to prevent duplicate side effects |
| Dead Letter Queue | Failed Kafka messages go to `order.placed.DLT` for inspection and replay |
| Outbox Pattern | Order Service writes event to an `outbox` table in the same DB transaction as the order insert, then a poller publishes to Kafka — prevents losing events on crash |
| Circuit Breaker | Resilience4j on the Order → Payment sync call — fails fast if Payment Service is down |
| Saga Pattern (eventual)| If Inventory finds stock insufficient after order is placed, it publishes `stock.insufficient` → Notification Service emails user, Order Service can compensate |
| Structured Logging | All logs include `traceId`, `spanId`, `orderId` for end-to-end correlation |
| Health Checks | Each service exposes `/actuator/health` — used by Kubernetes liveness/readiness probes |

---

## Local Development Setup (Docker Compose Services)

```
- postgres (shared for local dev, separate DBs per service)
- kafka
- redis
- zipkin
- eureka-server
- config-server
- order-service
- payment-service
- inventory-service
- shipping-service
- notification-service
- product-service
- api-gateway
```

---

## Build Sequence

Build in this order to respect dependencies — each service should be buildable and runnable before moving to the next.

### Phase 1 — Infrastructure First
Nothing works without these. Stand them up before writing any business logic.

```
Step 1: Config Server
  - All services fetch config from here on startup
  - Set up Git repo with application.yml files for each service
  - Verify: curl http://localhost:8888/order-service/default

Step 2: Eureka Server
  - All services register here for discovery
  - Depends on: Config Server
  - Verify: http://localhost:8761 shows the dashboard
```

---

### Phase 2 — Independent Business Services (No Kafka)
These have no Kafka dependency and no dependency on other business services.
Build and test them in isolation before wiring up the event flow.

```
Step 3: Product Service
  - CRUD for product catalog and pricing
  - Add Redis caching for product reads
  - Depends on: PostgreSQL, Redis, Eureka, Config Server
  - Verify: GET /products/{id} returns product with cache hit

Step 4: Payment Service
  - REST endpoint POST /payments/charge
  - Integrate Stripe SDK (or mock for dev)
  - Depends on: PostgreSQL, Eureka, Config Server
  - Verify: POST /payments/charge returns success/failure correctly
```

---

### Phase 3 — Core Order Flow
Order Service is the most complex. Build it after Payment Service exists so
the synchronous call can be tested end-to-end.

```
Step 5: Order Service
  - Implement order creation flow
  - Sync REST call to Payment Service (add Resilience4j circuit breaker)
  - Implement Outbox Pattern: write order + event to DB in one transaction
  - Kafka producer: publish OrderPlaced event from outbox poller
  - Depends on: PostgreSQL, Kafka, Payment Service, Eureka, Config Server
  - Verify: POST /orders → payment charged → OrderPlaced event visible in Kafka topic
```

---

### Phase 4 — Kafka Consumers
Build these after the OrderPlaced event is confirmed to be publishing correctly.
Each can be built and tested independently by manually producing test events.

```
Step 6: Inventory Service
  - Consume order.placed → deduct stock
  - Implement idempotency check using orderId
  - Publish stock.insufficient if stock too low
  - Configure Dead Letter Topic (order.placed.DLT)
  - Depends on: PostgreSQL, Kafka, Eureka, Config Server
  - Verify: consume test OrderPlaced event → stock decremented exactly once

Step 7: Shipping Service
  - Consume order.placed → create shipment record
  - Integrate courier API (or mock)
  - Depends on: PostgreSQL, Kafka, Eureka, Config Server
  - Verify: consume test event → shipment created with correct address

Step 8: Notification Service
  - Consume order.placed, payment.failed, stock.insufficient
  - Send confirmation email via SendGrid (or mock SMTP for dev)
  - Stateless — no database needed
  - Depends on: Kafka, SendGrid, Eureka, Config Server
  - Verify: consume test event → email received
```

---

### Phase 5 — API Gateway (Last)
Build this last once all services are running and reachable via Eureka.
It has nothing to test until the downstream services exist.

```
Step 9: API Gateway
  - Configure routes to all services by Eureka service name
  - Add JWT authentication filter
  - Add Redis-backed rate limiting
  - Depends on: Redis, Eureka, Config Server, all business services
  - Verify: all routes reachable through gateway, invalid JWT returns 401
```

---

### Build Sequence Summary

```
1. Config Server          ← no dependencies
2. Eureka Server          ← depends on Config Server
3. Product Service        ← depends on Postgres, Redis, Eureka
4. Payment Service        ← depends on Postgres, Eureka
5. Order Service          ← depends on Postgres, Kafka, Payment Service, Eureka
6. Inventory Service      ← depends on Postgres, Kafka, Eureka
7. Shipping Service       ← depends on Postgres, Kafka, Eureka
8. Notification Service   ← depends on Kafka, Eureka
9. API Gateway            ← depends on Redis, Eureka, all services
```

**Rule of thumb:** Infrastructure → Sync dependencies → Producers → Consumers → Gateway

---

## Summary

| # | Service | Type | DB | Kafka Role |
|---|---|---|---|---|
| 1 | API Gateway | Infrastructure | None | None |
| 2 | Order Service | Business | PostgreSQL | Producer |
| 3 | Payment Service | Business | PostgreSQL | None (sync) |
| 4 | Inventory Service | Business | PostgreSQL | Consumer |
| 5 | Shipping Service | Business | PostgreSQL | Consumer |
| 6 | Notification Service | Business | None | Consumer |
| 7 | Product Service | Business | PostgreSQL + Redis | None |
| 8 | Eureka Server | Infrastructure | None | None |
| 9 | Config Server | Infrastructure | Git repo | None |

**Total: 9 services** — 7 Spring Boot apps + 2 infrastructure services.

---

---

# Phase 2 — Running Instructions

> Independent business services: **Product Service** + **Payment Service** + **Mock Payment Vendor**
>
> Prerequisite: Phase 1 must be running (Config Server + Eureka Server).

---

## Services Added in Phase 2

| Service             | Port | Role                                                       | Dependencies                                  |
|---------------------|------|------------------------------------------------------------|-----------------------------------------------|
| Mock Payment Vendor | 8099 | Standalone mock payment gateway (simulates Stripe/PayPal) | None                                          |
| Product Service     | 8086 | Product catalog CRUD with Redis caching                    | PostgreSQL, Redis, Eureka, Config Server      |
| Payment Service     | 8082 | Payment processing — calls Mock Payment Vendor             | PostgreSQL, Eureka, Config Server, Mock Vendor |

---

## Mock Payment Vendor — Test Card Behavior

The vendor deterministically responds based on the last 4 digits of the card number:

| Last 4 Digits | Result             | Message                               |
|---------------|--------------------|---------------------------------------|
| `0000`        | DECLINED           | Card was declined by the issuer       |
| `1111`        | INSUFFICIENT_FUNDS | Insufficient funds on card            |
| `2222`        | EXPIRED_CARD       | Card has expired                      |
| `3333`        | LIMIT_EXCEEDED     | Transaction exceeds card limit        |
| amount > $10k | LIMIT_EXCEEDED     | Transaction exceeds card limit        |
| Any other     | SUCCEEDED          | Payment processed successfully        |

---

## Option A — Run Locally (without Docker)

Start services **in this order**.

### Step 1 — Start infrastructure (if not already running from Phase 1)

```bash
# Terminal 1 — Config Server
cd Order-Service/config-server
export CONFIG_REPO_URI=https://github.com/YOUR_ORG/ecommerce-config-repo
export GITHUB_USERNAME=your-username
export GITHUB_TOKEN=ghp_your_token
mvn spring-boot:run

# Terminal 2 — Eureka Server
cd Order-Service/eureka-server
mvn spring-boot:run

# You also need PostgreSQL and Redis running locally
# macOS: brew services start postgresql@16 && brew services start redis
```

### Step 2 — Create databases (one-time)

```bash
psql -U postgres -c "CREATE DATABASE product_db;"
psql -U postgres -c "CREATE DATABASE payment_db;"
```

### Step 3 — Start Mock Payment Vendor

```bash
# Terminal 3
cd Order-Service/mock-payment-vendor
mvn spring-boot:run
```

Verify:
```bash
curl http://localhost:8099/v1/health
# → Mock Payment Vendor is running
```

### Step 4 — Start Product Service

```bash
# Terminal 4
cd Order-Service/product-service
mvn spring-boot:run
```

Verify:
```bash
curl http://localhost:8086/actuator/health
# → {"status":"UP"}

curl http://localhost:8086/products
# → paginated list with 5 seeded products
```

### Step 5 — Start Payment Service

```bash
# Terminal 5
cd Order-Service/payment-service
export PAYMENT_VENDOR_URL=http://localhost:8099
mvn spring-boot:run
```

Verify:
```bash
curl http://localhost:8082/actuator/health
# → {"status":"UP"}
```

---

## Option B — Run with Docker Compose

```bash
cd Order-Service

# Start Phase 1 + Phase 2 (infrastructure + business services)
docker compose --profile phase1 --profile phase2 up -d

# Watch startup logs
docker compose logs -f mock-payment-vendor product-service payment-service
```

---

## Verification — API Smoke Tests

### Product Service

```bash
# List all products (5 seeded at startup)
curl http://localhost:8086/products

# Get a product by ID (replace with an actual UUID from the list above)
curl http://localhost:8086/products/{id}

# Get products by category
curl http://localhost:8086/products/category/Electronics

# Create a new product
curl -X POST http://localhost:8086/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mechanical Keyboard",
    "description": "TKL layout, Cherry MX switches",
    "price": 129.99,
    "category": "Electronics",
    "sku": "ELEC-KB-001",
    "stockQuantity": 30
  }'
```

### Payment Service — Successful charge

```bash
curl -X POST http://localhost:8082/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "00000000-0000-0000-0000-000000000001",
    "orderId": "00000000-0000-0000-0000-000000000099",
    "amount": 149.99,
    "currency": "USD",
    "cardNumber": "4111111111114242",
    "cardHolderName": "John Doe",
    "expiryMonth": "12",
    "expiryYear": "2027",
    "cvv": "123"
  }'
# → status: COMPLETED
```

### Payment Service — Declined card

```bash
curl -X POST http://localhost:8082/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "00000000-0000-0000-0000-000000000001",
    "amount": 50.00,
    "currency": "USD",
    "cardNumber": "4111111111110000",
    "cardHolderName": "John Doe",
    "expiryMonth": "12",
    "expiryYear": "2027",
    "cvv": "123"
  }'
# → status: FAILED, errorMessage: "DECLINED: Card was declined by the issuer"
```

### Payment Service — Get payment by order ID

```bash
curl http://localhost:8082/payments/order/{orderId}
```

### Mock Vendor — direct call

```bash
curl -X POST http://localhost:8099/v1/charges \
  -H "Content-Type: application/json" \
  -H "X-Api-Key: any-key-works-in-dev" \
  -d '{
    "amount": 99.99,
    "currency": "USD",
    "cardNumber": "4111111111111111",
    "cardHolderName": "Jane Smith",
    "expiryMonth": "06",
    "expiryYear": "2026",
    "cvv": "321",
    "orderId": "test-order-1"
  }'
```

---

## Phase 2 Verification Checklist

- [ ] Mock Payment Vendor: `GET http://localhost:8099/v1/health` → 200 OK
- [ ] Product Service: `GET http://localhost:8086/actuator/health` → `{"status":"UP"}`
- [ ] Product Service: `GET http://localhost:8086/products` → 5 seeded products returned
- [ ] Product Service: Redis cache hit on repeated `GET /products/{id}` calls (check logs: no DB query on 2nd call)
- [ ] Product Service registered in Eureka at `http://localhost:8761`
- [ ] Payment Service: `GET http://localhost:8082/actuator/health` → `{"status":"UP"}`
- [ ] Payment Service registered in Eureka at `http://localhost:8761`
- [ ] Successful charge: card `...4242` → `status: COMPLETED`
- [ ] Declined charge: card `...0000` → `status: FAILED`
- [ ] Double-charge same orderId → `409 Conflict`

---

## Troubleshooting

### Product Service fails with "Redis connection refused"

Redis must be running before Product Service starts:
```bash
# macOS
brew services start redis
redis-cli ping   # → PONG
```

### Payment Service returns 502 Bad Gateway

Mock Payment Vendor is not running or not reachable. Check:
```bash
curl http://localhost:8099/v1/health
```

### Flyway migration fails on startup

The database doesn't exist yet. Create it:
```bash
psql -U postgres -c "CREATE DATABASE product_db;"
psql -U postgres -c "CREATE DATABASE payment_db;"
```

### Service not appearing in Eureka

Config Server must be healthy first. The service fetches its config (including Eureka URL) from Config Server on startup. If Config Server is down, it retries 6 times then fails.

---

## Next Phase

Once Phase 2 is verified, proceed to **Phase 3**:
- Order Service (port 8081) — PostgreSQL + Kafka + calls Payment Service (sync) + Outbox Pattern + Resilience4j circuit breaker