# Runbooks

Operational procedures for BrightPlateform on-call and platform teams.

| Runbook | When to use |
|---------|-------------|
| [incident-response.md](./incident-response.md) | Security or availability incident |
| [brightgate-rolling-restart.md](./brightgate-rolling-restart.md) | Deploy new version |
| [redis-failover.md](./redis-failover.md) | Redis down / session loss |

## Quick contacts (fill in for your org)

| Role | Contact |
|------|---------|
| Platform on-call | _TBD_ |
| Security | _TBD_ |
| Database admin | _TBD_ |

## Severity levels

| Level | Example | Target response |
|-------|---------|-----------------|
| S1 | Auth completely down | 15 min |
| S2 | Portal down, OAuth up | 1 hour |
| S3 | Single replica unhealthy | 4 hours |
| S4 | Non-critical UI defect | Next sprint |
