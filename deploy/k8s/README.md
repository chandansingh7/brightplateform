# Kubernetes deployment

Deploy BrightGate with **2+ replicas**, **Redis** for shared sessions/rate limits, and **Prometheus** metrics.

## Prerequisites

- Kubernetes 1.26+
- Ingress controller (nginx recommended)
- PostgreSQL (managed or in-cluster — not included; point `BRIGHTPLATEFORM_DB_URL` at your instance)
- Prometheus Operator (optional, for `servicemonitor.yaml`)

## Build image

```bash
./gradlew :brightgate:bootJar
docker build -t brightgate:latest -f deploy/Dockerfile .
```

## Apply manifests

```bash
kubectl apply -f deploy/k8s/namespace.yaml
kubectl apply -f deploy/k8s/configmap.yaml
# Edit and apply secrets — never commit real values
kubectl apply -f deploy/k8s/secret.yaml
kubectl apply -f deploy/k8s/redis.yaml
kubectl apply -f deploy/k8s/brightgate-deployment.yaml
kubectl apply -f deploy/k8s/ingress.yaml
kubectl apply -f deploy/k8s/servicemonitor.yaml   # optional
```

## HA notes

| Component | HA approach |
|-----------|-------------|
| BrightGate | `replicas: 2+`, rolling updates, liveness/readiness probes |
| Sessions | Redis (`spring.session.store-type=redis`) — required in production profile |
| Rate limits | Redis-backed counters when `BRIGHTPLATEFORM_REDIS_ENABLED=true` |
| PostgreSQL | Use managed HA (RDS, Cloud SQL, Patroni) |
| Redis | Use Redis Sentinel/Cluster in production; sample manifest is single-node for dev |

## Probes

- **Liveness:** `GET /actuator/health/liveness`
- **Readiness:** `GET /actuator/health/readiness` (includes DB + Redis when enabled)
- **Metrics:** `GET /actuator/prometheus`

## Network policy

Block public access to:

- `/internal/**` (protect with `X-Admin-Api-Key` + network policy)
- PostgreSQL and Redis ports

See [docs/production-deployment.md](../../docs/production-deployment.md) and [docs/runbooks/README.md](../../docs/runbooks/README.md).
