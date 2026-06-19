# Production deployment

Run BrightGate in HA mode with Redis-backed sessions and observability.

## Local production simulation

```bash
./script/run-production.sh
```

This sets:

- `SPRING_PROFILES_ACTIVE=production`
- `BRIGHTPLATEFORM_REDIS_ENABLED=true`
- Starts PostgreSQL + Redis via Docker Compose

## Production checklist

### Infrastructure

- [ ] PostgreSQL HA (managed service or Patroni)
- [ ] Redis HA (Sentinel/Cluster/ElastiCache) — **required** for multiple BrightGate replicas
- [ ] TLS termination at ingress/load balancer
- [ ] `BRIGHT_GATE_ISSUER` matches public URL exactly

### Security

- [ ] `BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM=RS256` + `./script/generate-jwt-keys.sh`
- [ ] Strong `BRIGHTPLATEFORM_MFA_ENCRYPTION_KEY`
- [ ] `BRIGHTPLATEFORM_ADMIN_API_KEY` set; use for `/internal/**` and SIEM export
- [ ] Block `/internal/**` from public internet (network policy)
- [ ] Portal admin password rotated; bootstrap sync on restart

### Observability

- [ ] Scrape `GET /actuator/prometheus` (see `deploy/k8s/servicemonitor.yaml`)
- [ ] Alert on `up{job="brightgate"} == 0`
- [ ] Ship audit logs to SIEM (see [siem-integration.md](./siem-integration.md))
- [ ] Monitor `RATE_LIMIT_EXCEEDED` audit events

### HA validation

1. Run 2+ BrightGate replicas with Redis enabled
2. Sign in to portal on replica A
3. Refresh through load balancer — session should persist (Redis)
4. Kill one pod — traffic fails over without forced re-login

## Environment variables (production)

| Variable | Required | Notes |
|----------|----------|-------|
| `SPRING_PROFILES_ACTIVE` | Yes | `production` |
| `BRIGHTPLATEFORM_REDIS_ENABLED` | Yes | `true` |
| `BRIGHTPLATEFORM_REDIS_HOST` | Yes | Redis service hostname |
| `BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM` | Recommended | `RS256` |
| `BRIGHTPLATEFORM_ADMIN_API_KEY` | Recommended | Internal API + SIEM export |

## Kubernetes

See [deploy/k8s/README.md](../deploy/k8s/README.md).

## Runbooks

See [runbooks/README.md](./runbooks/README.md).
