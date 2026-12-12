# RabbitMQ Usage in Microservices — Backend Java Engineer Guide

RabbitMQ is a **message broker**. In a microservices system, it helps services communicate **asynchronously** using messages/events instead of always calling each other directly with HTTP.

In simple words:

```plain text
Service A publishes a message
RabbitMQ receives it
RabbitMQ routes it to one or more queues
Service B consumes the message later
```


---

# 1. Why Use RabbitMQ?

RabbitMQ is useful when you want to decouple services.

Without RabbitMQ:

```plain text
booking-service ---> HTTP ---> event-service
```


If `event-service` is down, `booking-service` may fail.

With RabbitMQ:

```plain text
booking-service ---> RabbitMQ ---> event-service
```


If `event-service` is down:

```plain text
RabbitMQ stores the message
event-service consumes it when it comes back
```


---

# 2. RabbitMQ Is Best For Events

RabbitMQ is usually used for things like:

```plain text
BookingCreated
BookingCancelled
PaymentCompleted
TicketGenerated
EmailNotificationRequested
UserRegistered
OrderPlaced
InventoryReserved
InvoiceCreated
```


These are facts/events that happened in the system.

Example:

```plain text
Booking was cancelled.
```


Not:

```plain text
Please return booking details now.
```


For immediate request/response data, HTTP is often better.

---

# 3. HTTP vs RabbitMQ

## Use HTTP when you need an immediate answer

Example:

```plain text
booking-service asks event-service:
"Are tickets available?"
```


The user is waiting for an answer.

```plain text
HTTP request/response is good here.
```


---

## Use RabbitMQ when something happened

Example:

```plain text
booking-service says:
"Booking was cancelled."
```


Other services can react later.

```plain text
RabbitMQ event messaging is good here.
```


---

# 4. Core RabbitMQ Concepts

## Producer

The service that sends messages.

Example:

```plain text
booking-service publishes BookingCancelledEvent
```


In Spring Boot, this is commonly done using:

```java
RabbitTemplate
```


---

## Consumer

The service that receives messages.

Example:

```plain text
event-service consumes BookingCancelledEvent
```


In Spring Boot, this is commonly done using:

```java
@RabbitListener
```


---

## Message

The data being sent.

Example:

```json
{
  "bookingId": 10,
  "eventId": 4,
  "userId": 8,
  "ticketTypes": {
    "VIP": 2,
    "Regular": 1
  }
}
```


A good message should contain enough data for the consumer to process it without unnecessary extra calls.

---

## Exchange

The exchange receives messages from producers and routes them to queues.

Producer usually sends message to:

```plain text
exchange + routing key
```


Example:

```plain text
exchange: booking.exchange
routing key: booking.cancelled
```


---

## Queue

A queue stores messages until a consumer processes them.

Example:

```plain text
booking.cancelled.queue
```


The consumer listens to the queue.

---

## Binding

A binding connects an exchange to a queue using a routing key.

Example:

```plain text
booking.exchange
    routing key: booking.cancelled
        ↓
booking.cancelled.queue
```


---

# 5. RabbitMQ Message Flow

Example: booking cancellation.

```plain text
booking-service
    |
    | publish BookingCancelledEvent
    | exchange = booking.exchange
    | routing key = booking.cancelled
    v
RabbitMQ exchange
    |
    | routes by binding
    v
booking.cancelled.queue
    |
    | consumed by
    v
event-service
    |
    | releases ticket quantities
    v
Database updated
```


---

# 6. Main Exchange Types

RabbitMQ has multiple exchange types.

## Direct Exchange

Routes by exact routing key.

Example:

```plain text
routing key: booking.cancelled
```


goes to queue bound with:

```plain text
booking.cancelled
```


Good for most simple microservice events.

Recommended for your current project.

---

## Topic Exchange

Routes by pattern.

Example routing keys:

```plain text
booking.created
booking.cancelled
payment.completed
payment.failed
```


Bindings can use patterns:

```plain text
booking.*
*.completed
payment.#
```


Meaning:

```plain text
* = one word
# = zero or more words
```


Useful for larger event systems.

---

## Fanout Exchange

Broadcasts messages to all bound queues.

Useful when multiple services need the same event.

Example:

```plain text
UserRegisteredEvent
```


Could be consumed by:

```plain text
email-service
notification-service
analytics-service
```


---

## Headers Exchange

Routes based on headers instead of routing key.

Less common.

---

# 7. Recommended Naming

Use clear names.

## Exchanges

```plain text
booking.exchange
payment.exchange
notification.exchange
```


Or one global topic exchange:

```plain text
app.events.exchange
```


## Routing keys

```plain text
booking.created
booking.cancelled
booking.confirmed
payment.completed
payment.failed
user.registered
```


## Queues

Queues should usually be named by the consumer and purpose.

```plain text
event-service.booking-cancelled.queue
notification-service.booking-created.queue
analytics-service.booking-created.queue
```


Why?

Because multiple services may consume the same event independently.

For example:

```plain text
BookingCancelledEvent
```


could be consumed by:

```plain text
event-service
notification-service
analytics-service
```


Each service should have its own queue.

Do not make all services share one queue unless you want load balancing between them.

---

# 8. One Queue vs Multiple Queues

## Same queue with multiple consumers

```plain text
booking.cancelled.queue
    ├── event-service instance 1
    └── event-service instance 2
```


RabbitMQ distributes messages between them.

This is good for scaling the same service.

---

## Different queues for different services

```plain text
booking.exchange
    ├── event-service.booking-cancelled.queue
    ├── notification-service.booking-cancelled.queue
    └── analytics-service.booking-cancelled.queue
```


Each service receives its own copy.

This is good for pub/sub.

---

# 9. Acknowledgements

RabbitMQ needs to know when a message was successfully processed.

## Auto acknowledgement

Message is considered done immediately when delivered.

Risky.

If the consumer crashes while processing, the message may be lost.

---

## Manual or framework-managed acknowledgement

In Spring Boot, by default, listener containers usually acknowledge after the listener method completes successfully.

Example:

```java
@RabbitListener(queues = "booking.cancelled.queue")
public void handle(BookingCancelledEvent event) {
    // process message
}
```


If the method succeeds:

```plain text
message acknowledged
removed from queue
```


If the method throws exception:

```plain text
message is rejected/requeued depending on configuration
```


---

# 10. Durable Queues and Persistent Messages

If RabbitMQ restarts, you do not want important messages to disappear.

Use durable queues:

```java
new Queue("booking.cancelled.queue", true)
```


Use durable exchanges:

```java
new DirectExchange("booking.exchange", true, false)
```


Spring AMQP usually sends persistent messages by default, but you should still understand the concept.

To survive broker restart:

```plain text
queue must be durable
exchange must be durable
message must be persistent
```


---

# 11. Idempotency Is Mandatory

RabbitMQ can deliver the same message more than once.

This is normal in distributed systems.

So your consumer must be idempotent:

```plain text
processing same message twice should not break data
```


Example problem:

```plain text
BookingCancelledEvent received twice
event-service releases tickets twice
```


Wrong:

```plain text
available tickets: 10 -> 12 -> 14
```


Correct:

```plain text
available tickets: 10 -> 12
second message is ignored
```


Solution:

```plain text
processed_booking_events table
```


Example columns:

```plain text
id
booking_id
event_type
processed_at
```


Unique constraint:

```plain text
booking_id + event_type
```


So this can only be processed once:

```plain text
booking_id = 55
event_type = BOOKING_CANCELLED
```


---

# 12. Transactions Matter

A common consumer flow:

```plain text
1. Receive message
2. Check if already processed
3. Update business table
4. Save processed message record
5. Commit transaction
6. Acknowledge message
```


You want steps 3 and 4 in the same DB transaction.

Example:

```java
@Transactional
public void handleBookingCancelled(BookingCancelledEvent event) {
    if (processedEventRepository.existsByBookingIdAndEventType(
            event.getBookingId(),
            BookingEventType.BOOKING_CANCELLED
    )) {
        return;
    }

    ticketTypeService.releaseTickets(event);

    processedEventRepository.save(new ProcessedBookingEvent(...));
}
```


If DB update fails, transaction rolls back and the message can be retried.

---

# 13. Retries

Sometimes message processing fails because of temporary issues:

```plain text
database unavailable
network timeout
temporary lock timeout
```


RabbitMQ/Spring can retry.

But be careful:

```plain text
retrying forever can block the queue
```


Use limited retries.

Example concept:

```plain text
try processing message 3 times
if still failing, send to dead-letter queue
```


---

# 14. Dead Letter Queue

A dead-letter queue stores failed messages after retries are exhausted.

Example:

```plain text
event-service.booking-cancelled.dlq
```


Flow:

```plain text
booking.cancelled.queue
    processing fails several times
        ↓
event-service.booking-cancelled.dlq
```


Then you can inspect the message manually.

Useful when:

```plain text
message has invalid eventId
ticket type does not exist
bad schema
unexpected business rule failure
```


---

# 15. Poison Messages

A poison message is a message that always fails.

Example:

```json
{
  "bookingId": 10,
  "eventId": 999999,
  "ticketTypes": {
    "VIP": 2
  }
}
```


If event `999999` does not exist, the consumer may fail forever.

You should not let one poison message block the whole queue forever.

Use:

```plain text
retry limit
dead-letter queue
logging/alerting
```


---

# 16. Message Schema Design

A message should contain:

```plain text
eventId/messageId
eventType
occurredAt
producer
payload
```


Example:

```json
{
  "messageId": "c1fd7cc4-cc21-45f2-8235-92a9cf5ef983",
  "eventType": "BOOKING_CANCELLED",
  "occurredAt": "2026-12-12T10:20:30",
  "bookingId": 55,
  "eventId": 9,
  "userId": 3,
  "ticketTypes": {
    "VIP": 2,
    "Regular": 1
  }
}
```


For idempotency, it is better to have a unique:

```plain text
messageId
```


But for your case, this also works:

```plain text
bookingId + eventType
```


Because each booking should only have one created and one cancelled event.

---

# 17. Event Versioning

Messages evolve over time.

Today:

```json
{
  "bookingId": 55,
  "eventId": 9
}
```


Tomorrow:

```json
{
  "bookingId": 55,
  "eventId": 9,
  "ticketTypes": {
    "VIP": 2
  }
}
```


Consumers should tolerate missing/new fields when possible.

Useful fields:

```json
{
  "eventVersion": 1
}
```


or routing keys like:

```plain text
booking.cancelled.v1
booking.cancelled.v2
```


Do not break existing consumers without planning.

---

# 18. Outbox Pattern

This is very important in real microservices.

Problem:

```plain text
booking-service saves booking in DB
then publishes RabbitMQ event
```


What if:

```plain text
DB save succeeds
RabbitMQ publish fails
```


Then booking exists, but no event is sent.

Another problem:

```plain text
RabbitMQ publish succeeds
DB transaction rolls back
```


Then consumers react to a booking that does not exist.

---

## Outbox solution

Instead of publishing directly:

```plain text
1. Save booking
2. Save message to outbox table in same DB transaction
3. Background worker reads outbox table
4. Worker publishes to RabbitMQ
5. Mark outbox record as sent
```


Example:

```plain text
booking table
booking_outbox table
```


Same transaction:

```plain text
insert booking
insert outbox event
```


This guarantees that the event is not lost if the transaction succeeds.

For learning projects, direct publish is okay.

For production, learn Outbox Pattern.

---

# 19. Inbox Pattern

The `processed_booking_events` table is basically an **Inbox Pattern**.

It means:

```plain text
consumer stores received/processed message IDs
```


This prevents duplicate processing.

Producer uses:

```plain text
Outbox Pattern
```


Consumer uses:

```plain text
Inbox Pattern
```


Together they make messaging more reliable.

---

# 20. Ordering

RabbitMQ generally preserves order inside a queue, but:

- retries can change effective processing order
- multiple consumers can process concurrently
- different queues do not share ordering
- requeued messages can appear again later

If order matters, be careful.

Example:

```plain text
BookingCreated
BookingCancelled
```


You do not want cancellation processed before creation if both affect state.

Possible solutions:

```plain text
single queue for related events
single consumer per key
state checks in DB
timestamps/version numbers
idempotency
```


For your case, `bookingId + eventType` helps, but you should still be aware of ordering.

---

# 21. Concurrency

If multiple consumers process messages at the same time, you can have race conditions.

Example:

```plain text
Two messages update same ticket type quantity
```


Solutions:

```plain text
@Transactional
PESSIMISTIC_WRITE lock
optimistic locking with @Version
database constraints
careful update queries
```


Your event service already uses pessimistic locking in ticket reservation/release logic, which is good.

---

# 22. RabbitMQ With Spring Boot

Main dependency:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```


Producer uses:

```java
RabbitTemplate
```


Consumer uses:

```java
@RabbitListener
```


Configuration uses:

```java
Queue
Exchange
Binding
MessageConverter
```


---

# 23. Basic Spring Boot Producer Example

```java
@Service
public class BookingEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public BookingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        rabbitTemplate.convertAndSend(
                "booking.exchange",
                "booking.cancelled",
                event
        );
    }
}
```


---

# 24. Basic Spring Boot Consumer Example

```java
@Component
public class BookingCancelledConsumer {

    private final BookingEventInventoryService bookingEventInventoryService;

    public BookingCancelledConsumer(BookingEventInventoryService bookingEventInventoryService) {
        this.bookingEventInventoryService = bookingEventInventoryService;
    }

    @RabbitListener(queues = "event-service.booking-cancelled.queue")
    public void handleBookingCancelled(BookingCancelledEvent event) {
        bookingEventInventoryService.handleBookingCancelled(event);
    }
}
```


---

# 25. JSON Message Converter

For Java objects, configure JSON conversion.

```java
@Configuration
public class RabbitMqConfig {

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
```


This allows sending/receiving objects like:

```java
BookingCancelledEvent
```


as JSON.

---

# 26. Recommended RabbitMQ Config Example

```java
@Configuration
public class RabbitMqConfig {

    public static final String BOOKING_EXCHANGE = "booking.exchange";
    public static final String BOOKING_CANCELLED_QUEUE = "event-service.booking-cancelled.queue";
    public static final String BOOKING_CANCELLED_ROUTING_KEY = "booking.cancelled";

    @Bean
    public DirectExchange bookingExchange() {
        return new DirectExchange(BOOKING_EXCHANGE, true, false);
    }

    @Bean
    public Queue bookingCancelledQueue() {
        return new Queue(BOOKING_CANCELLED_QUEUE, true);
    }

    @Bean
    public Binding bookingCancelledBinding() {
        return BindingBuilder
                .bind(bookingCancelledQueue())
                .to(bookingExchange())
                .with(BOOKING_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
```


---

# 27. Error Handling Strategy

You should decide what happens when consumer fails.

Common strategy:

```plain text
1. Try processing message.
2. If temporary failure, retry.
3. If still failing, send to DLQ.
4. Log error with message payload.
5. Alert developer/admin.
```


Do not silently ignore failures.

Do not retry forever without limit.

---

# 28. Monitoring RabbitMQ

You should monitor:

```plain text
queue depth
unacked messages
consumer count
message publish rate
message consume rate
dead-letter queue count
connection count
memory/disk usage
```


RabbitMQ management UI:

```plain text
http://localhost:15672
```


Default local credentials:

```plain text
guest / guest
```


---

# 29. Security

Do not use `guest/guest` in production.

Use:

```plain text
custom username/password
virtual hosts
permissions
TLS if needed
network restrictions
```


Example:

```plain text
username: booking_service
vhost: tazkara
permissions only for booking exchange
```


---

# 30. Common Mistakes

## Mistake 1: Updating same data through HTTP and RabbitMQ

Example:

```plain text
booking-service calls /release
booking-service publishes BookingCancelledEvent
event-service consumer also releases tickets
```


Result:

```plain text
tickets released twice
```


Pick one owner for each state change.

---

## Mistake 2: No idempotency

Duplicate messages can happen.

Always design consumers to handle duplicates.

---

## Mistake 3: Message does not contain enough data

Bad:

```json
{
  "bookingId": 10
}
```


Consumer then has to call booking-service to know what happened.

Better:

```json
{
  "bookingId": 10,
  "eventId": 3,
  "ticketTypes": {
    "VIP": 2
  }
}
```


---

## Mistake 4: Assuming RabbitMQ means immediate consistency

RabbitMQ gives eventual consistency.

Example:

```plain text
booking-service cancels booking
event-service releases tickets a few milliseconds later
```


There is a short delay.

Your system should tolerate this.

---

## Mistake 5: No DLQ

Failed messages can block processing or disappear depending on config.

Always use DLQ for important queues.

---

## Mistake 6: Publishing before DB commit

Do not publish an event before your DB transaction succeeds.

Better:

```plain text
save DB changes
then publish
```


Best:

```plain text
Outbox Pattern
```


---

# 31. How RabbitMQ Fits Your Current Project

For your project:

## Booking creation

Because you already have multiple ticket types and need immediate availability check, this flow is good:

```plain text
booking-service calls event-service /reserve
event-service reserves ticket types
booking-service creates booking
booking-service publishes BookingCreatedEvent
```


But:

```plain text
BookingCreatedEvent should not reserve tickets again.
```


Otherwise, duplicate deduction happens.

---

## Booking cancellation

You can move this to RabbitMQ:

```plain text
booking-service cancels booking
booking-service publishes BookingCancelledEvent with ticketTypes map
event-service consumes event
event-service releases ticket quantities
event-service stores processed_booking_events record
```


This avoids direct HTTP release call.

---

# 32. Practical Checklist for Any RabbitMQ Integration

Before adding a new event, ask:

## Producer side

```plain text
Which service owns this event?
When exactly should the event be published?
Should it be published after DB commit?
What payload is needed?
What exchange?
What routing key?
Do we need Outbox Pattern?
```


## Broker side

```plain text
Which exchange type?
Which queue?
Is the queue durable?
Is there a DLQ?
How many consumers?
```


## Consumer side

```plain text
What service consumes it?
Is the handler idempotent?
What unique message key prevents duplicates?
What happens on failure?
Should it retry?
Should it dead-letter?
Does processing need a DB transaction?
```


---

# 33. Minimum You Should Know as a Java Backend Engineer

If you want to be comfortable integrating RabbitMQ with Spring Boot microservices, learn these well:

```plain text
Producer / Consumer
Exchange / Queue / Binding
Routing keys
Direct vs Topic exchange
Durable queues
Acknowledgements
Retries
Dead-letter queues
Idempotency
Outbox Pattern
Inbox Pattern
JSON message conversion
Consumer transactions
Monitoring RabbitMQ UI
```


---

# 34. Best Practices Summary

## Do

```plain text
Use events for things that happened.
Use durable queues for important messages.
Use JSON message converter.
Use idempotent consumers.
Use processed message table.
Use @Transactional in consumers.
Use DLQ for failed messages.
Use clear routing keys.
Include enough data in event payload.
Monitor queues.
```


## Do not

```plain text
Do not use RabbitMQ as a replacement for every HTTP call.
Do not update the same state through both HTTP and RabbitMQ.
Do not assume messages are processed only once.
Do not ignore duplicate messages.
Do not publish before DB commit.
Do not retry poison messages forever.
Do not use guest/guest in production.
```


---

# 35. Mental Model

Think of RabbitMQ like this:

```plain text
HTTP asks questions.
RabbitMQ announces facts.
```


Examples:

```plain text
HTTP:
"Can I reserve 2 VIP tickets?"

RabbitMQ:
"Booking 55 was cancelled."
```


That mindset helps you choose the correct communication style.