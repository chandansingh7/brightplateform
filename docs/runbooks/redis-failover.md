# Runbook: Redis failover

## Symptoms

- Users forced to re-login frequently
- Readiness probe shows Redis DOWN
- Rate limits inconsistent across replicas
- Logs: `RedisConnectionFailureException`

## Impact

| Feature | Without Redis |
|---------|----------------|
| Portal sessions | Sticky sessions only (breaks with LB) |
| Rate limits | Per-instance (weaker protection) |
| HA | Not supported |

## Immediate actions

1. Confirm Redis process/pod health
2. If single-node Redis crashed: restart Redis pod/container
3. If managed Redis (ElastiCache/Memorystore): fail over to replica via provider console
4. BrightGate replicas recover automatically when Redis is UP

## Verification

```bash
redis-cli -h $BRIGHTPLATEFORM_REDIS_HOST ping
curl -s http://localhost:8080/actuator/health/readiness | jq .
```

## Production recommendation

Replace single-node `deploy/k8s/redis.yaml` with:

- AWS ElastiCache Redis (Multi-AZ)
- Redis Sentinel (3+ nodes)
- Redis Cluster for large scale

Update `BRIGHTPLATEFORM_REDIS_HOST` to point at HA endpoint.

## Prevention

- Enable persistence (`appendonly yes`) — included in docker-compose
- Monitor Redis memory and connection count
- Alert when readiness reports Redis down
