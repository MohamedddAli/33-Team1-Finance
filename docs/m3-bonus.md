# M3 Bonus Infrastructure

## CI/CD

The GitHub Actions workflow in `.github/workflows/ci.yml` runs a focused JUnit suite, Maven packaging, and Docker image builds for pushes to `feat/**`, pushes to `main`, and pull requests targeting `main`.

Feature branches and pull requests build local Docker images for services with module Dockerfiles. Pushes to `main` build and push those images to GitHub Container Registry using `GITHUB_TOKEN`.

Current Docker image coverage:

- `user-service`
- `account-service`
- `transaction-service`
- `budget-service`
- `reporting-service`
- `api-gateway`

Local CI-equivalent checks:

```powershell
mvn -pl user-service -Dtest=TransactionEventConsumerTest test
mvn -pl transaction-service '-Dtest=SagaFeedbackListenerTest,TransactionServiceCompletionSagaTest,TransactionServiceVoidTest' test
mvn -pl budget-service -Dtest=BudgetServiceImplTest test
mvn -pl reporting-service test
mvn clean package -DskipTests
```

The full `mvn test` reactor still includes application-context tests that require live PostgreSQL and related service dependencies. The focused suite above covers the bonus/event logic that can run locally without external services.

## Full Testing Suite

Existing focused tests cover:

- service business logic with mocked collaborators in budget, reporting, transaction, and user flows
- transaction saga completion/void publishing behavior
- RabbitMQ listener compensation behavior for report feedback
- reporting saga behavior for `report.initiated`, success, and simulated snapshot failure paths

Run the focused suite with the commands in the CI/CD section. Run the full external-dependency check after starting infrastructure:

```powershell
docker compose up -d
mvn test
```

## Circuit Breaker

The codebase already has Feign clients. Completing the circuit-breaker bonus requires adding the Resilience4j starter to the service build files and wiring fallback responses in service code. Those files were intentionally left unchanged because this bonus pass is limited to bonus-scope infrastructure/config files only.

## Ingress

Ingress is available as an alternative access path for the api-gateway and routes path-based traffic to it on port `8080`.

```powershell
minikube addons enable ingress
kubectl apply -f k8s/ingress/api-gateway-ingress.yaml
kubectl get ingress -n financetracker
curl http://$(minikube ip)/api/budgets/user/1/active-count
```

Protected endpoints require a valid JWT token.

## Horizontal Pod Autoscaler

The HPA targets the `transaction-service` deployment, scales from 1 to 5 replicas, and targets 50 percent average CPU utilization.

```powershell
minikube addons enable metrics-server
kubectl apply -f k8s/hpa/transaction-service-hpa.yaml
kubectl get hpa -n financetracker
kubectl top pods -n financetracker
```

Suggested load generator:

```powershell
kubectl run -i --tty load-generator --rm --image=busybox --restart=Never -- /bin/sh
while true; do wget -q -O- http://api-gateway.financetracker.svc.cluster.local:8080/api/transactions || true; done
```

Protected endpoints require a valid JWT token. HPA CPU utilization also requires the target deployment containers to define CPU requests.
