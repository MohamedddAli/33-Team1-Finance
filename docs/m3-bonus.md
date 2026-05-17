# M3 Bonus Infrastructure

## CI/CD

The GitHub Actions workflow in `.github/workflows/ci.yml` runs Maven tests and packaging for pushes to `feat/**`, pushes to `main`, and pull requests targeting `main`.

Feature branches and pull requests build local Docker images for services with module Dockerfiles. Pushes to `main` build and push those images to GitHub Container Registry using `GITHUB_TOKEN`.

Current Docker image coverage:

- `user-service`
- `account-service`
- `transaction-service`
- `budget-service`
- `reporting-service`

TODO: add `api-gateway/Dockerfile` before including the gateway image in CI.

## Ingress

Ingress is added as an alternative to NodePort access and routes path-based traffic to the `api-gateway` service on port `8080`.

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
