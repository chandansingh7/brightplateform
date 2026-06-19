# Runbook: BrightGate rolling restart

## When

Deploying a new BrightGate version or config change.

## Prerequisites

- Production profile with Redis enabled
- 2+ replicas in Kubernetes (or load-balanced VMs)
- Database migrations applied (Flyway runs on startup)

## Steps

### Kubernetes

```bash
kubectl -n brightplateform set image deployment/brightgate brightgate=brightgate:NEW_TAG
kubectl -n brightplateform rollout status deployment/brightgate
kubectl -n brightplateform get pods -l app=brightgate
```

### Local / VM

```bash
./script/run-production.sh   # or systemd restart per instance, one at a time
```

## Verification

1. `GET /actuator/health/readiness` → UP on all instances
2. Portal login → dashboard loads
3. OAuth authorize flow for a test client completes
4. Existing portal sessions survive (Redis) — no forced logout

## Rollback

```bash
kubectl -n brightplateform rollout undo deployment/brightgate
```

## Notes

- Flyway migrations are forward-only; test migrations in staging first
- Do not run multiple versions with incompatible schema simultaneously
