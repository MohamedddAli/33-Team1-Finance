# Finance Tracker M3 - Docker Runtime Guide

This guide explains the containerization, networking, and runtime startup processes for the **Reporting Service** and its supporting infrastructure. 

## 1. Docker Compose Overview

The `docker-compose.yaml` file defines the entire ecosystem required to run the Finance Tracker application, including all microservices and underlying data stores. 

### Key Infrastructure Components
- **RabbitMQ (`finance-rabbitmq`)**: Used for asynchronous event-driven communication. Mapped to ports `5672` (AMQP) and `15672` (Management UI).
- **PostgreSQL (`reporting-postgres`)**: Relational database for reporting service. Mapped to `5437` externally.
- **MongoDB (`finance-mongo`)**: Used for activity logs and analytics.
- **Redis (`finance-redis`)**: Used for caching data.

## 2. Container Networking

Docker Compose automatically creates a default bridge network. Services refer to each other using their service name as the hostname.

- **RabbitMQ Connection**: The `reporting-service` reaches RabbitMQ at `rabbitmq:5672` via the internal Docker network. 
- **Database Connection**: Reaches PostgreSQL via `jdbc:postgresql://reporting-postgres:5432/financedb-reporting`.
- **API Gateway Routing**: The `api-gateway` listens on port `30080` (host) and routes traffic targeting `/api/reports/**` directly to the internal IP of the `reporting-service:8080`.

**Note:** The `reporting-service` also exposes port `8084` to the host directly. This is useful for testing without routing through the API Gateway.

## 3. Runtime Startup Steps

### Validating Configuration
Before starting the cluster, validate that the docker-compose YAML has no structural errors:
```bash
docker compose -f docker-compose.yaml config
```

### Starting the Cluster
To start the services and rebuild their images:
```bash
docker compose -f docker-compose.yaml up --build
```
*Tip: Append `-d` to run the containers in detached (background) mode.*

### Service Startup Order
To ensure stability, `depends_on` is heavily utilized:
1. Databases, Redis, and RabbitMQ spin up first.
2. `user-service`, `account-service`, etc. begin to start.
3. `reporting-service` waits for databases, RabbitMQ, and core services.
4. `api-gateway` waits for all services.

## 4. Troubleshooting Common Failures

### 1. RabbitMQ Connection Refused
**Symptom**: `reporting-service` logs show `Connection refused` for RabbitMQ.
**Explanation**: Either RabbitMQ hasn't finished booting, or `application.yml` is ignoring environment variables.
**Fix**: Ensure `spring.rabbitmq.host` in your `application.yml` is correctly indented and not nested under `spring.data.redis`.

### 2. Port Conflicts
**Symptom**: `Bind for 0.0.0.0:8084 failed: port is already allocated`
**Explanation**: Another application on your host machine is already using port 8084.
**Fix**: Stop the conflicting application or alter the host port mapping in `docker-compose.yaml`.

### 3. Missing Environment Variables
**Symptom**: Services fail to communicate (e.g., Feign clients throw `UnknownHostException`).
**Explanation**: The `USER_SERVICE_URL`, `ACCOUNT_SERVICE_URL`, etc., are missing or incorrect in `docker-compose.yaml`.
**Fix**: Ensure cross-service references use `http://<service-name>:8080`.

## 5. Fetching Logs
To debug startup failures for the reporting service:
```bash
docker compose logs reporting-service
```
Add `-f` to follow the logs interactively.
