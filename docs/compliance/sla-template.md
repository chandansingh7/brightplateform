# Service Level Agreement (template)

> **Template only.** Customize with your legal team before customer use.

## Service: BrightPlateform Identity (BrightGate)

**Provider:** _Your Company Name_  
**Customer:** _Customer Name_  
**Effective date:** _YYYY-MM-DD_

---

## 1. Service description

Self-hosted OAuth2/OIDC identity and access management including:

- User authentication (password, MFA, federation)
- OAuth2/OIDC token issuance
- Developer portal for application and user administration
- Audit logging

## 2. Availability commitment

| Tier | Monthly uptime | Credit |
|------|----------------|--------|
| Standard | 99.5% | 5% of monthly fee per 0.5% below target |
| Premium | 99.9% | 10% of monthly fee per 0.1% below target |

**Uptime** = `(total_minutes - downtime_minutes) / total_minutes`  
**Downtime** = BrightGate `/actuator/health/readiness` unavailable for > 5 consecutive minutes, excluding scheduled maintenance.

### Exclusions

- Customer network or DNS failures
- Scheduled maintenance (≥ 72 h notice)
- Force majeure
- Customer misconfiguration

## 3. Scheduled maintenance

- Window: _Sundays 02:00–06:00 UTC_ (example)
- Notification: ≥ 72 hours via email/status page
- Emergency patches: best-effort notice

## 4. Support response times

| Priority | Definition | Response | Update cadence |
|----------|------------|----------|----------------|
| P1 | Auth completely unavailable | 1 hour | Every 2 hours |
| P2 | Major feature degraded | 4 hours | Daily |
| P3 | Minor issue | 1 business day | Weekly |
| P4 | Question / enhancement | 3 business days | As needed |

**Support hours:** _24×7 for P1/P2; business hours for P3/P4_ (customize)

## 5. Security commitments

- Critical security patches within **72 hours** of verified disclosure
- Audit log retention: **90 days** minimum (customize)
- Incident notification to Customer within **24 hours** of confirmed breach affecting Customer data

## 6. Data handling

- Customer identity data stored in Customer-designated region: _TBD_
- Sub-processors listed in DPA: _TBD_
- Data export available via SCIM and audit API

## 7. Term and termination

- Initial term: _12 months_
- Data export period post-termination: _30 days_

---

**Provider signature:** _______________  
**Customer signature:** _______________
