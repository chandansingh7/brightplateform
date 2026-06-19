# SIEM integration

Export BrightPlateform audit events to your Security Information and Event Management platform.

## Audit sources

| Source | Format | Use case |
|--------|--------|----------|
| Portal **Audit log** | UI | Ad-hoc investigation |
| `GET /internal/audit/export` | JSON | Automated SIEM ingestion |
| PostgreSQL `audit_logs` table | SQL | Bulk historical export |
| Prometheus metrics | Time series | Rate/abuse alerting |

## API export (recommended)

```bash
curl -s "https://auth.example.com/internal/audit/export?tenantId=00000000-0000-0000-0000-000000000001&limit=500" \
  -H "X-Admin-Api-Key: $BRIGHTPLATEFORM_ADMIN_API_KEY" \
  > audit-export.json
```

Incremental polling with `since` (ISO-8601):

```bash
curl -s "https://auth.example.com/internal/audit/export?tenantId=TENANT_UUID&since=2026-06-18T00:00:00Z&limit=1000" \
  -H "X-Admin-Api-Key: $BRIGHTPLATEFORM_ADMIN_API_KEY"
```

### Response fields

| Field | Description |
|-------|-------------|
| `action` | e.g. `PORTAL_LOGIN_SUCCESS`, `OAUTH_TOKEN_ISSUED` |
| `actorUserId` | User who performed action (nullable) |
| `resourceType` / `resourceId` | Affected resource |
| `ipAddress` / `userAgent` | Client metadata |
| `createdAt` | Event timestamp (UTC) |

## SIEM platform examples

### Splunk (HTTP Event Collector)

Schedule a cron job or Lambda to poll `/internal/audit/export` and POST each entry to HEC.

### Elastic / OpenSearch

Use Logstash `http_poller` input → index `brightplateform-audit-*`.

### Datadog

Custom check script polling export endpoint; map `action` to `@evt.name`.

## High-value alerts

| Audit action | Alert threshold |
|--------------|-----------------|
| `USER_LOGIN_FAILED` | > 50 / 5 min per IP |
| `RATE_LIMIT_EXCEEDED` | Any sustained spike |
| `USER_MFA_FAILED` | > 10 / user / hour |
| `PORTAL_LOGIN_FAILED` | > 20 / 5 min |

## Security

- Restrict `/internal/**` to cluster internal network
- Require `X-Admin-Api-Key` (enabled when `BRIGHTPLATEFORM_ADMIN_API_KEY` is set)
- Rotate API key quarterly
- Never expose export endpoint on public internet without mTLS

See [threat-model.md](./threat-model.md) and [compliance/soc2-control-mapping.md](./compliance/soc2-control-mapping.md).
