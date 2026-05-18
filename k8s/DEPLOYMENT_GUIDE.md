# Kubernetes Deployment Guide

This directory contains all Kubernetes manifests required to deploy the FinanceTracker microservices system.

## Prerequisites

1. **Kubernetes Cluster** - minikube (local), EKS (AWS), GKE (Google Cloud), AKS (Azure), or any K8s cluster
2. **kubectl** - Configured to connect to your cluster
3. **Docker Images** - Built and available (either locally or in a registry)

## Directory Structure

```
k8s/
├── namespaces/           # Kubernetes namespaces
├── configmaps/          # Application configuration (non-sensitive)
├── secrets/             # Sensitive data (credentials, tokens)
├── deployments/         # Microservice deployments
├── statefulsets/        # Stateful components (databases, cache)
├── services/            # Service definitions for networking
├── ingress/             # API Gateway ingress routing
├── pvcs/                # Persistent volume claims
├── hpa/                 # Horizontal pod autoscaling (future)
└── monitoring/          # Monitoring stack (Prometheus, Loki, Grafana)
```

## Deployment Instructions

### Step 1: Create Namespace

```bash
kubectl apply -f k8s/namespaces/financetracker-namespace.yaml
```

Verify:
```bash
kubectl get namespaces | grep financetracker
```

### Step 2: Create Secrets

```bash
kubectl apply -f k8s/secrets/
```

Verify:
```bash
kubectl get secrets -n financetracker
```

You should see:
- account-postgres-secret
- budget-postgres-secret
- jwt-secret
- mongodb-secret
- neo4j-secret
- rabbitmq-secret
- redis-secret
- reporting-postgres-secret
- transaction-postgres-secret
- user-postgres-secret

### Step 3: Create ConfigMaps

```bash
kubectl apply -f k8s/configmaps/
```

Verify:
```bash
kubectl get configmaps -n financetracker
```

You should see ConfigMaps for all 6 services:
- account-service-config
- api-gateway-config
- budget-service-config
- reporting-service-config
- transaction-service-config
- user-service-config

### Step 4: Create Persistent Volumes (if not auto-provisioned)

For cloud environments (EKS, GKE, AKS), PVCs are typically auto-provisioned. For minikube:

```bash
kubectl apply -f k8s/pvcs/
```

### Step 5: Deploy Infrastructure (Databases & Message Brokers)

These should be deployed FIRST before microservices:

```bash
# PostgreSQL instances
kubectl apply -f k8s/statefulsets/user-postgres-statefulset.yaml
kubectl apply -f k8s/statefulsets/account-postgres-statefulset.yaml
kubectl apply -f k8s/statefulsets/transaction-postgres-statefulset.yaml
kubectl apply -f k8s/statefulsets/reporting-postgres-statefulset.yaml

# MongoDB
kubectl apply -f k8s/statefulsets/mongo-statefulset.yaml

# Redis
kubectl apply -f k8s/statefulsets/redis-statefulset.yaml

# RabbitMQ
kubectl apply -f k8s/deployments/rabbitmq-deployment.yaml

# Elasticsearch
kubectl apply -f k8s/deployments/elasticsearch-deployment.yaml

# Neo4j
kubectl apply -f k8s/deployments/neo4j-deployment.yaml

# Cassandra (uses existing statefulset)
kubectl apply -f k8s/statefulsets/cassandra-statefulset.yaml
```

Wait for all infrastructure to be ready:
```bash
kubectl wait --for=condition=ready pod -l app=user-postgres -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=account-postgres -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=transaction-postgres -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=reporting-postgres -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=mongo -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=redis -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=rabbitmq -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=elasticsearch -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=neo4j -n financetracker --timeout=300s
kubectl wait --for=condition=ready pod -l app=cassandra -n financetracker --timeout=300s
```

Check status:
```bash
kubectl get statefulsets -n financetracker
kubectl get deployments -n financetracker | grep -E "(rabbitmq|elasticsearch|neo4j)"
```

### Step 6: Create Services

```bash
kubectl apply -f k8s/services/
```

Verify:
```bash
kubectl get svc -n financetracker
```

### Step 7: Deploy Microservices

These services depend on infrastructure being ready:

```bash
kubectl apply -f k8s/deployments/user-service-deployment.yaml
kubectl apply -f k8s/deployments/account-service-deployment.yaml
kubectl apply -f k8s/deployments/transaction-service-deployment.yaml
kubectl apply -f k8s/deployments/budget-service-deployment.yaml
kubectl apply -f k8s/deployments/reporting-service-deployment.yaml
kubectl apply -f k8s/deployments/api-gateway-deployment.yaml
```

Wait for deployments:
```bash
kubectl rollout status deployment/user-service -n financetracker --timeout=300s
kubectl rollout status deployment/account-service -n financetracker --timeout=300s
kubectl rollout status deployment/transaction-service -n financetracker --timeout=300s
kubectl rollout status deployment/budget-service -n financetracker --timeout=300s
kubectl rollout status deployment/reporting-service -n financetracker --timeout=300s
kubectl rollout status deployment/api-gateway -n financetracker --timeout=300s
```

Verify all deployments:
```bash
kubectl get deployments -n financetracker
```

### Step 8: Setup Ingress

For minikube, enable the ingress addon:
```bash
minikube addons enable ingress
```

Then apply the ingress:
```bash
kubectl apply -f k8s/ingress/api-gateway-ingress.yaml
```

For production clusters, update the ingress configuration as needed for your environment.

## Monitoring & Verification

### Check All Resources

```bash
kubectl get all -n financetracker
```

### View Logs

```bash
# View logs for a specific service
kubectl logs -n financetracker deployment/user-service

# Follow logs in real-time
kubectl logs -f -n financetracker deployment/user-service

# View logs from all instances of a service
kubectl logs -n financetracker -l app=user-service
```

### Access Services

**From within the cluster:**
```bash
# Service DNS names are available within cluster
user-service:8080
account-service:8080
transaction-service:8080
budget-service:8080
reporting-service:8080
api-gateway:8080
```

**From outside the cluster (minikube):**
```bash
# Get minikube IP
minikube ip

# Port forward to access services
kubectl port-forward -n financetracker svc/api-gateway 30080:8080

# Then access at http://localhost:30080
```

**RabbitMQ Management Console:**
```bash
kubectl port-forward -n financetracker svc/rabbitmq 15672:15672
# Access at http://localhost:15672 (username: guest, password: guest)
```

**MongoDB:**
```bash
kubectl port-forward -n financetracker svc/mongo 27017:27017
```

**Redis:**
```bash
kubectl port-forward -n financetracker svc/redis 6379:6379
```

**Elasticsearch:**
```bash
kubectl port-forward -n financetracker svc/elasticsearch 9200:9200
```

**Neo4j:**
```bash
kubectl port-forward -n financetracker svc/neo4j 7474:7474
```

### Check Pod Status

```bash
kubectl get pods -n financetracker
kubectl get pods -n financetracker -o wide  # With node info
kubectl describe pod <pod-name> -n financetracker  # Full details
```

### Check Events

```bash
kubectl get events -n financetracker --sort-by='.lastTimestamp'
```

## Troubleshooting

### Pod Not Starting

```bash
# Check pod status and events
kubectl describe pod <pod-name> -n financetracker

# Check logs
kubectl logs <pod-name> -n financetracker

# Check resource constraints
kubectl top pod -n financetracker
kubectl top nodes
```

### Connection Issues Between Services

```bash
# Test DNS resolution
kubectl run -it --rm debug --image=busybox --restart=Never -- nslookup user-service.financetracker.svc.cluster.local

# Test service connectivity
kubectl run -it --rm debug --image=curlimages/curl --restart=Never -- curl http://user-service:8080/actuator/health
```

### Database Connection Issues

```bash
# Check if databases are ready
kubectl logs -n financetracker -l app=user-postgres
kubectl exec -it user-postgres-0 -n financetracker -- psql -U postgres -d financedb-users -c "SELECT 1"
```

### Rebuild and Redeploy

If you need to rebuild images and redeploy:

```bash
# Rebuild images from project root
mvn clean package docker:build

# Force pull new images
kubectl rollout restart deployment/user-service -n financetracker
kubectl rollout restart deployment/account-service -n financetracker
kubectl rollout restart deployment/transaction-service -n financetracker
kubectl rollout restart deployment/budget-service -n financetracker
kubectl rollout restart deployment/reporting-service -n financetracker
kubectl rollout restart deployment/api-gateway -n financetracker
```

## Scaling

### Manual Scaling

```bash
kubectl scale deployment/user-service --replicas=3 -n financetracker
```

### Horizontal Pod Autoscaling (HPA)

Configure HPA in `k8s/hpa/` (to be implemented)

## Cleanup

To remove all resources:

```bash
# Delete all in the namespace
kubectl delete namespace financetracker

# Or selectively delete
kubectl delete -f k8s/deployments/ -n financetracker
kubectl delete -f k8s/statefulsets/ -n financetracker
kubectl delete -f k8s/services/ -n financetracker
kubectl delete -f k8s/configmaps/ -n financetracker
kubectl delete -f k8s/secrets/ -n financetracker
kubectl delete -f k8s/pvcs/ -n financetracker
```

## Production Recommendations

1. **Use a container registry** (Docker Hub, ECR, GCR, etc.) instead of local images
2. **Implement resource limits** in deployments (CPU, memory)
3. **Enable security policies** - RBAC, Network Policies
4. **Set up monitoring** - Prometheus, Grafana, Loki
5. **Use sealed secrets** instead of plain Secrets
6. **Implement ingress** with TLS certificates
7. **Use ConfigMaps and Secrets** separately for different environments (dev/staging/prod)
8. **Enable pod disruption budgets** for high availability
9. **Configure readiness and liveness probes** appropriately
10. **Use persistent volumes** with backup strategies

## Quick Deploy All (Requires Infrastructure Ready)

```bash
#!/bin/bash

echo "Creating namespace..."
kubectl apply -f k8s/namespaces/

echo "Creating secrets..."
kubectl apply -f k8s/secrets/

echo "Creating configmaps..."
kubectl apply -f k8s/configmaps/

echo "Creating PVCs..."
kubectl apply -f k8s/pvcs/

echo "Deploying infrastructure..."
kubectl apply -f k8s/statefulsets/
kubectl apply -f k8s/deployments/rabbitmq-deployment.yaml
kubectl apply -f k8s/deployments/elasticsearch-deployment.yaml
kubectl apply -f k8s/deployments/neo4j-deployment.yaml

echo "Waiting for infrastructure..."
sleep 30

echo "Creating services..."
kubectl apply -f k8s/services/

echo "Deploying microservices..."
kubectl apply -f k8s/deployments/user-service-deployment.yaml
kubectl apply -f k8s/deployments/account-service-deployment.yaml
kubectl apply -f k8s/deployments/transaction-service-deployment.yaml
kubectl apply -f k8s/deployments/budget-service-deployment.yaml
kubectl apply -f k8s/deployments/reporting-service-deployment.yaml
kubectl apply -f k8s/deployments/api-gateway-deployment.yaml

echo "Deploying ingress..."
kubectl apply -f k8s/ingress/

echo "Deployment complete!"
kubectl get all -n financetracker
```

Save as `deploy-k8s.sh`, make executable (`chmod +x deploy-k8s.sh`), and run (`./deploy-k8s.sh`).
