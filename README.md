# Tazkara - Event Ticketing & Reservation Platform

**Tazkara** is a microservices-based event ticketing platform built with **Spring Boot 4**, **Spring Cloud Gateway**, **Spring Cloud Config**, **Spring Security (JWT)**, **RabbitMQ**, **Micrometer Tracing & Zipkin**, and **Docker**. It provides a complete event lifecycle: identity management, event creation, real-time ticket inventory with concurrency protection (zero overselling), booking holds with automatic expiration, event-driven ticket release via RabbitMQ, payment simulation, centralized Git-backed configuration, end-to-end distributed tracing, and a unified API Gateway with aggregated Swagger UI.

---

## 🏛 Architecture Diagram

The system uses the **Database-per-Service** pattern for loose coupling and service independence.

![Architecture Diagram](https://lh3.googleusercontent.com/d/1AtfuwZxVr_2ni9OM10mw-v3hS9IsQQP6=w1200)

---

## 🔌 Ports, Management & Swagger Links

When running via Docker Compose, **`api-gateway` (`8080`)** is the unified HTTP entry point with aggregated Swagger UI, while the backend microservices (`identity-service`, `event-service`, `booking-service`) also publish their ports (`8081`, `8082`, `8083`) for direct access and debugging.

| Service | Port | Database / Storage | UI / Swagger |
| :--- | :---: | :--- | :--- |
| **api-gateway** | `8080` | — | [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) (Aggregated) |
| **identity-service** | `8081` | `jdbc:h2:file:./data/identitydb` | [http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html) or `/identity/v3/api-docs` |
| **event-service** | `8082` | `jdbc:h2:file:./data/eventdb` | [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html) or `/events/v3/api-docs` |
| **booking-service** | `8083` | `jdbc:h2:file:./data/bookingdb` | [http://localhost:8083/swagger-ui/index.html](http://localhost:8083/swagger-ui/index.html) or `/bookings/v3/api-docs` |
| **config-server** | `8888` | External Git repo (`tazkara-configuration`) | [http://localhost:8888/actuator/health](http://localhost:8888/actuator/health) |
| **rabbitmq** | `5678` (AMQP `5672`) / `15672` | `rabbitmq-data` volume | [http://localhost:15672](http://localhost:15672) (`guest` / `guest`) |
| **zipkin** | `9411` | In-memory (Zipkin) | [http://localhost:9411](http://localhost:9411) |

---

## 🚀 How to Run

### Option 1: Docker Compose (Recommended)
```bash
docker compose up --build
```
*To run in the background, add `-d`. To stop: `docker compose down`.*

### Option 2: Run Locally (Maven)
Make sure you have **Java 17+** installed:
```bash
# Terminal 1: Config Server (start first so services can fetch remote configuration)
cd config-server && ./mvnw clean spring-boot:run

# Terminal 2: Identity Service
cd identity-service && ./mvnw clean spring-boot:run

# Terminal 3: Event Service
cd event-service && ./mvnw clean spring-boot:run

# Terminal 4: Booking Service
cd booking-service && ./mvnw clean spring-boot:run

# Terminal 5: API Gateway
cd api-gateway && ./mvnw clean spring-boot:run
```

---

## 👥 Demo Accounts & Main-Flow Walkthrough

### Pre-seeded Accounts
| Role | Username | Email | Password |
| :--- | :--- | :--- | :--- |
| **Organizer** | `organizer_demo` | `organizer@tazkara.com` | `Password123!` |
| **Attendee** | `attendee_demo` | `attendee@tazkara.com` | `Password123!` |

*(A sample event `"Tazkara Tech Summit 2026"` is pre-seeded and published automatically on startup).*

### Main-Flow Walkthrough

![Main-Flow Walkthrough](https://lh3.googleusercontent.com/d/1_lwB6RsQs56x0cr3wFFHxTUPwz8AQHMW)

1. **Authenticate**: Log in via `POST /api/auth/login` to receive a JWT token. Pass this token in the `Authorization: Bearer <token>` header for subsequent requests.
2. **Create & Publish Event (Organizer)**: Create an event draft (`POST /api/events`), add ticket types, and publish it (`PATCH /api/events/{id}/publish`).
3. **Browse Catalog (Attendee)**: Search public events with dynamic filters (`GET /api/events`).
4. **Reserve Tickets**: Reserve tickets (`POST /api/bookings/event/{id}`). If valid, a 10-minute hold is placed, inventory is decremented, and the booking is set to `PENDING_PAYMENT`.
5. **Pay & Confirm**: Pay within 10 minutes (`POST /api/payments/pay/{bookingId}`). The booking transitions to `CONFIRMED`.

---

## 💡 Design Decisions

### 1. Synchronous vs. Asynchronous Interactions
- **Synchronous (REST via `RestClient`)**:
  - Used for user-facing flows (login, event search, placing bookings, making payments).
  - Used for immediate inventory reservation and expiry/event-cancellation flows: `booking-service` synchronously reserves inventory in `event-service` during booking creation and releases expired holds via REST, while `event-service` calls `booking-service` when an event is cancelled to trigger refunds.
- **Asynchronous / Decoupled**:
  - **Transactional Outbox & RabbitMQ Messaging**: `booking-service` (`BookingService`, `PaymentService`) persists `OutboxEvent` records (`BookingCreatedEvent`, `BookingCancelledEvent`, `PaymentCompletedEvent`) in the same database transaction as the business change via `OutboxService`. `OutboxEventPublisher` polls pending events every 5 seconds (batch size 50, exponential backoff up to 10 retries) and publishes them to `booking.exchange` (`DirectExchange`).
  - **Idempotent Consumers, Retries & DLQ**: `event-service` consumes `booking.created.queue`, `booking.cancelled.queue`, and `payment.completed.queue` with `ProcessedBookingEvent` idempotency tracking. Listener retries are enabled (`max-attempts=3`, exponential backoff from `1s` to `10s`) with `default-requeue-rejected=false`, routing failed messages to `booking.dlx` dead-letter queues (`booking.created.dlq`, `booking.cancelled.dlq`, `payment.completed.dlq`).
  - **Background Expiry Task**: Overdue holds are cleaned up in the background without blocking users.
  - **Domain Events (Spring Events)**: Internal booking status updates (`CONFIRMED`, `CANCELLED`, `EXPIRED`) fire `BookingStatusChangedEvent` handled by decoupled listeners for audit logging and email notifications.

### 2. Inventory Cooperation (Event & Booking)
- `event-service` is the single source of truth for event data and ticket quantities.
- When an attendee books, `booking-service` calls `PUT /api/ticket-types/reserve` on `event-service` and publishes a `BookingCreatedEvent` to RabbitMQ.
- `booking-service` captures a **price snapshot** at creation time. Any future price changes by the organizer do not affect existing bookings.
- When an attendee cancels a booking, `booking-service` publishes a `BookingCancelledEvent` (carrying ticket type counts) to RabbitMQ. `event-service` consumes it via `BookingCancelledConsumer` and delegates to `BookingEventInventoryService`, which checks `ProcessedBookingEventService` for idempotency before releasing the tickets and recording the event as processed.
- When an unpaid booking hold expires, `booking-service` calls `PUT /api/ticket-types/release` to return tickets to inventory.

### 3. Overselling Prevention
- High concurrency can cause overselling if multiple requests read the same ticket count at once.
- Solved using **Pessimistic Write Locking (`SELECT ... FOR UPDATE`)** in `event-service`.
- Concurrent reservation requests are serialized at the database row level: the first request decrements stock and commits; subsequent requests see updated stock and fail cleanly with HTTP 400 if tickets are sold out.

### 4. Service-to-Service Security
- End-user requests validate stateless JWT tokens.
- When a service makes a user-driven call to another service (e.g., event cancellation calling booking cancellation), the incoming JWT `Bearer` token is forwarded in the HTTP `Authorization` header.
- Internal service-to-service endpoints (like ticket reservation/release) run within the internal network perimeter.

### 5. Partial Failures
- If the call from `booking-service` to `event-service` to reserve tickets fails, no booking is created and the client gets an immediate error.
- During hold expiration, if `booking-service` fails to reach `event-service` to release tickets, the database transaction rolls back. The booking remains in `PENDING_PAYMENT` and the scheduler safely retries on the next tick.

### 6. Expiry Job (Multi-Threading Conflict Resolution)
- A background scheduler runs every 60 seconds looking for bookings where `expiresAt < now()` and status is `PENDING_PAYMENT`.
- **Race Condition Handling**: An attendee might click "Pay" at the exact same second the expiry job runs. Both the payment endpoint and the expiry job acquire a row-level lock (`findByIdForUpdate`).
  - If **payment wins**: status becomes `CONFIRMED`; the expiry job sees the status change and skips it.
  - If **expiry wins**: status becomes `EXPIRED` and tickets are freed; the payment endpoint sees `EXPIRED` and rejects the charge.

### 7. API Gateway, Aggregated Docs & Port Mapping
- **Single Entry Point**: `api-gateway` (Spring Cloud Gateway WebFlux on port `8080`) routes external requests by path:
  - `/api/auth/**`, `/api/users/**` → `identity-service` (`8081`)
  - `/api/events/**`, `/api/ticket-types/**` → `event-service` (`8082`)
  - `/api/bookings/**`, `/api/payments/**` → `booking-service` (`8083`)
- **Docker Port Mapping**: In `docker-compose.yml`, `api-gateway` (`8080`) serves as the unified gateway while `identity-service` (`8081`), `event-service` (`8082`), and `booking-service` (`8083`) also map their ports to the host for direct service access.
- **Aggregated Swagger UI & CORS**: `api-gateway` rewrites `/identity/v3/api-docs`, `/events/v3/api-docs`, and `/bookings/v3/api-docs` to each service's `/v3/api-docs`, presenting all three APIs in one Swagger UI at `http://localhost:8080/swagger-ui.html`. Each service's `OpenApiConfig` sets the server URL to `/` so "Try it out" requests route through the gateway. Global CORS is configured at the gateway for `http://localhost:3000` and `http://localhost:5173`, and Actuator exposes `health`, `info`, and `gateway` endpoints.

### 8. Centralized Configuration (Spring Cloud Config)
- `config-server` (port `8888`, `clone-on-start=true`) serves shared and service-specific properties from the external Git repository (`mohammadshoubash2002/tazkara-configuration`, `configuration/` search path on `main`).
- All microservices (`api-gateway`, `identity-service`, `event-service`, `booking-service`) use Spring Boot's `spring.config.import` (`optional:configserver:http://localhost:8888` locally, overridden to `configserver:http://config-server:8888` via `SPRING_CONFIG_IMPORT` in `docker-compose.yml`), replacing legacy `bootstrap.yml` files and eliminating duplicated local properties.

### 9. Distributed Tracing & Observability (Micrometer + Zipkin)
- **End-to-End Tracing**: `api-gateway`, `identity-service`, `event-service`, and `booking-service` include `spring-boot-starter-actuator`, `spring-boot-micrometer-tracing-brave`, and `spring-boot-starter-zipkin` to generate and export trace spans to Zipkin (`http://zipkin:9411/api/v2/spans` in Docker via `ZIPKIN_ENDPOINT`, `http://localhost:9411/api/v2/spans` locally).
- **HTTP Trace Propagation**: `EventService`, `BookingService`, `BookingExpiryService`, `PaymentService`, and `DatabaseUserDetailsService` build `RestClient` from an injected `RestClient.Builder` rather than calling `RestClient.create()`, ensuring trace context headers propagate across synchronous service-to-service REST calls.
- **RabbitMQ Trace Propagation**: `RabbitMqConfig` in `booking-service` enables `rabbitTemplate.setObservationEnabled(true)` alongside `spring.rabbitmq.template.observation-enabled=true` and `spring.rabbitmq.listener.simple.observation-enabled=true` so trace IDs flow seamlessly across asynchronous RabbitMQ events.

---

## 🏗 Patterns Used & Where

| Pattern | Where Used | Purpose |
| :--- | :--- | :--- |
| **Database-per-Service** | All 3 services | Independent schemas (`identitydb`, `eventdb`, `bookingdb`) ensuring data isolation and loose coupling. |
| **Pessimistic Locking** | `event-service`, `booking-service` | `SELECT ... FOR UPDATE` prevents overselling and payment/expiry race conditions under high concurrency. |
| **Domain Events / Observer** | `booking-service` | `ApplicationEventPublisher` triggers audit logging and notification listeners without blocking the main transaction. |
| **Specification Pattern** | `event-service` | Dynamic filtering of events by keyword, city, and dates using Spring Data JPA `Specification`. |
| **Builder & DTO Pattern** | All services | Immutable transfer of data between layers and structured entity construction. |
| **Scheduled Task** | `booking-service` | `@Scheduled` cron/fixed-rate job for automatic ticket release upon hold expiration. |
| **Strategy & Factory** | `booking-service` | Strategy pattern is used for payment processing and factory pattern is used for creating payment processors. |
| **Event-Driven Messaging (RabbitMQ)** | `booking-service`, `event-service` | `DirectExchange` (`booking.exchange`), durable queues (`booking.created.queue`, `booking.cancelled.queue`, `payment.completed.queue`), and JSON serialization (`JacksonJsonMessageConverter`) decouple booking and payment lifecycle events from inventory processing. |
| **Transactional Outbox** | `booking-service` | `OutboxEvent` and `OutboxEventPublisher` persist events atomically with business transactions and publish them reliably to RabbitMQ with exponential-backoff retries. |
| **Dead-Letter Queue (DLQ) & Retry** | `event-service` | Failed messages are retried up to 3 times with exponential backoff before routing via `booking.dlx` to `booking.created.dlq`, `booking.cancelled.dlq`, and `payment.completed.dlq`. |
| **Idempotent Consumer** | `event-service` | `ProcessedBookingEvent` tracks processed `(bookingId, eventType)` pairs so redelivered RabbitMQ messages never process twice. |
| **API Gateway** | `api-gateway` | Spring Cloud Gateway WebFlux provides path-based routing, aggregated OpenAPI/Swagger UI, and global CORS. |
| **Externalized Configuration** | `config-server`, all services | Centralizes shared and per-service/profile properties in a Git repository via Spring Cloud Config Server. |
| **Distributed Tracing** | `api-gateway`, `identity-service`, `event-service`, `booking-service`, `zipkin` | Micrometer Tracing (Brave) + Zipkin tracks requests across REST (`RestClient.Builder`) and RabbitMQ (`RabbitTemplate` / `@RabbitListener`) under a unified trace ID. |

---

## 📌 Assumptions

- **Currency**: System operates exclusively in **USD ($)** with 2 decimal places (`BigDecimal`).
- **Ticket Limits**: Hard limit of **6 tickets per attendee per event** across active bookings.
- **Hold Duration**: Ticket hold duration is 10 minutes before unpaid bookings expire.
- **Event Lead Time**: Events must be scheduled at least 24 hours in advance.
- **Payment Gateway**: Payment processing is simulated internally (no real external card processor).

---

## ⚠️ Known Limitations

- **In-Memory Internal Domain Events**: Cross-service booking events use RabbitMQ, while internal `BookingStatusChangedEvent` notifications (audit logging and email) still use Spring's in-process `ApplicationEventPublisher`.
- **H2 File Database**: Uses embedded H2 databases suitable for development and demos rather than production-grade external databases (PostgreSQL/MySQL).
