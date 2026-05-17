# Observability Debug Guide

## 1. Start Minikube

```bash
minikube start
```

## 2. Apply manifests

```bash
kubectl apply -f k8s/namespaces/
kubectl apply -f k8s/secrets/
kubectl apply -f k8s/configmaps/
kubectl apply -f k8s/pvcs/
kubectl apply -f k8s/statefulsets/
kubectl apply -f k8s/services/
kubectl apply -f k8s/deployments/
kubectl apply -f k8s/api-gateway/
kubectl apply -f k8s/monitoring/
```

## 3. Check pods

```bash
kubectl get pods -n financetracker
kubectl get pods -n monitoring
```

## 4. Check service logs

```bash
kubectl logs -n financetracker deployment/user-service
kubectl logs -n financetracker deployment/transaction-service
```

## 5. Port-forward Grafana

```bash
kubectl port-forward -n monitoring svc/grafana 30030:3000
```

## 6. Open Grafana

Open:

```text
http://localhost:30030
```

Default credentials:

```text
admin/admin
```

## 7. Check Loki datasource in Grafana

Go to Explore, select Loki, and run:

```logql
{app="financetracker"}
```

## 8. Check one service logs

```logql
{app="financetracker", service="transaction-service"}
```

## 9. Check error logs

```logql
{app="financetracker", service="transaction-service", level="ERROR"}
```

## 10. Check correlation trace

Send a request with a known correlation ID:

```bash
curl -H "Authorization: Bearer <token>" \
     -H "X-Correlation-ID: demo-123" \
     http://$(minikube ip):30080/api/transactions/user/1/summary
```

Then query Loki:

```logql
{app="financetracker"} | json | correlationId="demo-123"
```

## 11. Check RabbitMQ logs

Trigger a saga or any endpoint that publishes an event, such as registering a user, deactivating a user, approving/completing/voiding a transaction, rating an account, or generating a report.

Then query:

```logql
{app="financetracker"} |~ "Published|Consuming|Processed"
```

## 12. Check Prometheus targets

Port-forward Prometheus:

```bash
kubectl port-forward -n monitoring svc/prometheus 9090:9090
```

Open:

```text
http://localhost:9090/targets
```

All five service targets should be `UP`:

- `user-service`
- `account-service`
- `transaction-service`
- `budget-service`
- `reporting-service`

## 13. Check metrics in Prometheus

```promql
http_server_requests_seconds_count
```

```promql
jvm_memory_used_bytes
```

Service-specific examples:

```promql
sum(rate(http_server_requests_seconds_count{job="transaction-service"}[5m])) by (uri)
```

```promql
histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket{job="transaction-service"}[5m])) by (le, uri))
```

```promql
sum(jvm_memory_used_bytes{job="transaction-service", area="heap"})
```

## 14. Common fixes

- If no logs appear in Loki, check `LOKI_URL`, Kubernetes DNS, Loki pod readiness, and each service's `logback-spring.xml`.
- If logs appear in `kubectl logs` but not Loki, the Loki4J URL or appender configuration is wrong.
- If Grafana panels are empty but Explore works, dashboard LogQL labels are wrong.
- If Prometheus panels are empty, check job names and `/actuator/prometheus` exposure.
- If `correlationId` is missing, check api-gateway forwarding and each servlet service's `CorrelationIdFilter`.
- If RabbitMQ logs have no `correlationId`, check publisher message headers and consumer MDC setup.
