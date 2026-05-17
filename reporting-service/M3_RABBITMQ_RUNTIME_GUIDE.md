# M3 RabbitMQ Runtime Guide

This document outlines the RabbitMQ messaging integration for the Finance Tracker M3 Reporting Service.

## 1. RabbitMQ Concepts in this Project

RabbitMQ is used as the message broker to handle asynchronous event notifications across microservices.
The `reporting-service` relies on it to capture various system events (e.g., transactions created, user registered, budget exceeded) without blocking the HTTP request thread.

- **Exchanges**: Services publish their events to designated exchanges (e.g., `transaction.exchange`, `budget.exchange`).
- **Queues**: The reporting service binds its own queues (e.g., `reporting.transaction.queue`) to these exchanges.
- **Routing Keys**: Used to filter messages. For example, the reporting service might listen to `#` (all events) or specific keys like `transaction.created`.

## 2. Configuration Setup

The Spring Boot application connects to RabbitMQ using properties defined in `application.yml` and environment variables.

```yaml
spring:
  rabbitmq:
    host: ${SPRING_RABBITMQ_HOST:rabbitmq}
    port: ${SPRING_RABBITMQ_PORT:5672}
    username: ${SPRING_RABBITMQ_USERNAME:guest}
    password: ${SPRING_RABBITMQ_PASSWORD:guest}
```

### Important Runtime Fix
Previously, `rabbitmq` was incorrectly nested under `spring.data.redis` in the configuration file, causing connection failures inside Docker (defaulting to `localhost`). This has been corrected to ensure Spring Boot's AutoConfiguration detects the credentials correctly.

## 3. Communication Flow

1. **Publisher** (e.g., Transaction Service): Completes a database operation and drops an event message into RabbitMQ.
2. **RabbitMQ Broker**: Routes the message from the Exchange to the bound Queue.
3. **Consumer** (Reporting Service): The `@RabbitListener` annotated methods intercept the payload from the queue, deserialize the JSON, and log/process the event (often saving it to MongoDB).

## 4. Verifying RabbitMQ Connectivity

1. **Check Logs on Startup**:
   If the configuration is correct, you should see logs similar to:
   ```
   INFO  o.s.a.r.c.CachingConnectionFactory - Attempting to connect to: [rabbitmq:5672]
   INFO  o.s.a.r.c.CachingConnectionFactory - Created new connection: rabbitConnectionFactory#xxx
   ```

2. **Access RabbitMQ Management UI**:
   You can monitor exchanges, queues, and messages by opening:
   http://localhost:15672 (Credentials: `guest` / `guest`)

3. **Common Issues**:
   - `AmqpConnectException`: Indicates that the `rabbitmq` container is down, or `spring.rabbitmq.host` is incorrect.
   - `MessageConversionException`: Payload sent does not match the expected JSON structure in the `@RabbitListener`.
