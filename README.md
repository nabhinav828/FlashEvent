# FlashEvent — High-Volume Booking Engine

A multi-service ticket booking system that demonstrates solving the **"Thundering Herd"** problem: 100,000 users trying to buy the same 50 tickets simultaneously.

## Architecture

```mermaid
flowchart LR
  subgraph clients [Clients]
    User[100K Users]
  end

  subgraph edge [Edge Service]
    GW[Spring Cloud Gateway]
    RL[Rate Limit Bucket4j]
  end

  subgraph core [Core Services]
    BS[Booking Service]
    IS[Inventory Service]
    PS[Payment Stub]
  end

  subgraph kafka [Kafka]
    T1[TicketRequestTopic]
    T2[PaymentEventsTopic]
  end

  subgraph data [Data]
    PG[(PostgreSQL)]
    Redis[(Redis)]
  end

  User --> GW
  GW --> RL
  RL --> BS
  BS --> IS
  BS --> PS
  BS --> T1
  T1 --> BS
  BS --> T2
  T2 --> BS
  IS --> Redis
  BS --> PG
```

## Tech Stack

- **Java 21** (Virtual Threads for high-throughput concurrency)
- **Spring Boot 3.4+**
- **PostgreSQL** (primary data)
- **Redis** (inventory counters, distributed locking, idempotency)
- **Apache Kafka** (async order processing)
- **Docker Compose** (local dev)

## Run with One Command

```bash
docker compose up --build
```

Spins up: Postgres, Redis, Zookeeper, Kafka, Booking Service, Inventory Service, Payment Stub, Edge Service (API Gateway).

- **Gateway:** http://localhost:8080
- **Booking API:** http://localhost:8080/api/
- **Inventory:** http://localhost:8080/inventory/
- **Payment:** http://localhost:8080/pay/

## Project Layout

| Folder               | Purpose                                          |
| -------------------- | ------------------------------------------------ |
| `edge-service/`      | Spring Cloud Gateway, rate limiting              |
| `inventory-service/` | Redis locking, Lua atomic decrement              |
| `booking-service/`   | Reservations, Saga choreography, Order Processor |
| `payment-stub/`      | Simulated bank (2s delay), idempotency           |
| `load-test/`         | K6 scripts for load testing                      |

## Phases

- **Phase 1 (Naive):** JDBC check-then-decrement; load test shows overselling (e.g. 55–105 tickets sold for 50 available).
- **Phase 2:** Virtual Threads + Redis inventory + distributed lock (no overselling).
- **Phase 3:** Kafka decoupling + Order Processor + Saga on payment failure. Set `booking.use-async-booking=true` so `POST /book-ticket` publishes to `ticket-requests` and returns "request accepted"; Order Processor consumes, reserves, writes to DB, publishes `SeatReservedEvent`. Spike of traffic becomes a stream so the DB is not hammered at once.

## Why Virtual Threads

All services use `spring.threads.virtual.enabled=true`. Under high concurrency (many blocking I/O calls to DB, Redis, Kafka), virtual threads allow a large number of concurrent requests without a huge platform-thread pool, improving throughput and reducing memory use. This is the recommended setting for Spring Boot 3.x when handling "thundering herd" traffic.

## Load Test

From repo root, with stack running (`docker compose up -d`):

```bash
# Phase 1 (naive oversell): Run only postgres + booking-service, set booking.use-inventory-service=false.
# Hit booking direct — expect overselling (reservation count > 50 for 50 seats).
k6 run load-test/oversell.js -e BASE_URL=http://localhost:8081

# Phase 2/3 (full stack): docker compose up -d, then hit via gateway — expect exactly 50 reservations.
k6 run load-test/oversell.js -e BASE_URL=http://localhost:8080
```

After the run, check reservation count: `curl "http://localhost:8081/api/reservations/count?eventId=1"`. Phase 1 will often show a count > 50; Phase 2/3 should show 50.

## Highlights

- **Virtual Threads:** `spring.threads.virtual.enabled=true` for high throughput under load.
- **Distributed Locking:** Redis lock (Redisson) with TTL so a crashed node does not hold inventory forever.
- **Saga (Choreography):** On `PaymentFailedEvent`, release seat via Inventory Service.
- **Idempotency:** Payment Stub uses `Idempotency-Key` + Redis so the user is never charged twice.
- **Rate Limiting:** Bucket4j at the gateway to mitigate DDoS and bot scalping.
