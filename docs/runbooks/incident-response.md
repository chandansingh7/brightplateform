# Runbook: Incident response

## 1. Triage (first 5 minutes)

1. Check BrightGate health: `GET /actuator/health/readiness`
2. Check PostgreSQL connectivity (readiness probe detail)
3. Check Redis if production profile: `redis-cli -h $HOST ping`
4. Review recent audit log in portal → **Audit log**
5. Assign severity (see [README.md](./README.md))

## 2. Common scenarios

### Auth endpoints returning 503

- **Cause:** DB or Redis unreachable
- **Action:** Restore datastore; roll back deployment if schema migration failed
- **Verify:** `curl -s https://auth.example.com/health`

### Spike in `USER_LOGIN_FAILED`

- **Cause:** Credential stuffing
- **Action:** Confirm rate limits active (Redis enabled); block offending IPs at WAF; review lockout thresholds

### Portal login works on one node only

- **Cause:** Redis sessions disabled or Redis split-brain
- **Action:** Enable Redis; verify all replicas use same `BRIGHTPLATEFORM_REDIS_HOST`

### Token validation failures in consuming apps

- **Cause:** Issuer mismatch or JWT key rotation
- **Action:** Align `BRIGHT_GATE_ISSUER`; if RS256 rotation, update JWKS consumers

## 3. Communication

- Post status update within 15 min for S1/S2
- Document timeline, root cause, and remediation in post-incident review

## 4. Post-incident

- [ ] Update runbook if steps were missing
- [ ] Add monitoring/alert if detection was slow
- [ ] Rotate secrets if compromise suspected
