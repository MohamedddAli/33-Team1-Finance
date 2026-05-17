# M3 Reporting Service Test Commands

This document contains all necessary commands and scripts to test the runtime configuration, deployment, and health of the Reporting Service.

## 1. Maven Unit and Integration Tests

To run the Java-based tests locally without requiring Docker:
```bash
mvn -f reporting-service/pom.xml clean test
```

## 2. Docker Compose Verification

Before starting the containers, validate the YAML configuration to ensure there are no syntax or structural issues:
```bash
docker compose -f docker-compose.yaml config
```

## 3. Starting the Environment

To spin up the entire cluster including RabbitMQ, PostgreSQL, Mongo, and the microservices:
```bash
docker compose -f docker-compose.yaml up --build -d
```
*Note: The `-d` flag runs the containers in the background.*

## 4. Health Endpoint Checks

Once the services are running, verify that the Reporting Service is healthy and properly registered.

### Direct Check (Bypassing Gateway)
The reporting service maps internal port `8080` to host port `8084`:
```bash
curl -i http://localhost:8084/api/reports/events/health
```

### Gateway Check (End-to-end)
The `api-gateway` listens on port `30080` and maps `/api/reports/**` to the reporting service:
```bash
curl -i http://localhost:30080/api/reports/events/health
```

## 5. Automated PowerShell Script

We have provided a comprehensive test script located at `scripts/test-reporting-m3.ps1`. 
This script sequentially runs configuration checks, maven tests, docker deployment, and automated health checks.

**Usage:**
```powershell
.\scripts\test-reporting-m3.ps1
```

## 6. Logs & Debugging

To view logs specifically for the reporting service and monitor RabbitMQ connection issues:
```bash
docker compose logs -f reporting-service
```
