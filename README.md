# BrightPlateform

Self-hosted SSO + IAM platform for the Bright product family. Pairs with **BrightStatus** as the first OAuth2/OIDC relying party.

| Module | Purpose |
|--------|---------|
| **brightgate** | SSO gateway — OAuth2/OIDC endpoints, session, CORS |
| **brightidentity** | IAM core — users, roles, permissions, tenants |
| **brightauth** | Auth engine — passwords, JWT, refresh tokens |
| **lumenid** | Client SDK for consuming apps |

See [PLAN.md](./PLAN.md) for architecture, phases, and naming conventions.

## Prerequisites

- Java 17+
- Docker (for local PostgreSQL)

## Quick start

```bash
# 1. Copy env template and set secrets locally
cp .env.example .env

# 2. Start PostgreSQL
docker compose up -d

# 3. Build all modules
./gradlew build

# 4. Run BrightGate
./gradlew :brightgate:bootRun
```

BrightGate listens on `http://localhost:8080`.

## Docker Hub

Build and publish the BrightGate image:

```bash
# Set your Docker Hub username in .env
echo 'DOCKERHUB_USERNAME=your-dockerhub-user' >> .env

./script/docker-build.sh
docker login
./script/docker-push.sh
```

Run the full stack from Docker Hub:

```bash
export DOCKER_IMAGE=your-dockerhub-user/brightgate:latest
docker compose -f docker-compose.prod.yml up -d
```

| Endpoint | Description |
|----------|-------------|
| `GET /health` | Health check |
| [Swagger UI](http://localhost:8080/docs) | Interactive API documentation |
| [Developer portal](http://localhost:8080/portal/login) | Admin UI (apps, users, audit) |

Full documentation: [docs/README.md](./docs/README.md) · SSO onboarding: [docs/sso-onboarding.md](./docs/sso-onboarding.md) · API guide: [docs/api-reference.md](./docs/api-reference.md)

## Project layout

```text
brightplateform/            # Gradle root (multi-module)
├── brightgate/             # Deployable Spring Boot app
├── brightidentity/         # IAM domain + Flyway migrations
├── brightauth/             # Auth library
├── lumenid/                # OIDC client SDK
├── settings.gradle         # Groovy Gradle settings
├── build.gradle            # Root Groovy build
├── docker-compose.yml
└── PLAN.md
```

## Configuration

All secrets via environment variables — see `.env.example`. Never commit `.env` or JWT keys.

| Variable | Description |
|----------|-------------|
| `BRIGHTPLATEFORM_DB_URL` | PostgreSQL JDBC URL |
| `BRIGHTPLATEFORM_DB_USER` | Database user |
| `BRIGHTPLATEFORM_DB_PASSWORD` | Database password |
| `BRIGHTPLATEFORM_JWT_SECRET` | JWT signing secret |
| `BRIGHT_GATE_PORT` | BrightGate HTTP port (default 8080) |
| `BRIGHT_GATE_ISSUER` | OIDC issuer URL |

## Development phases

- **Phase 0** — Scaffold
- **Phase 1** — BrightIdentity entities + Flyway
- **Phase 2** — BrightAuth JWT + password hashing
- **Phase 3** — BrightGate OIDC MVP
- **Phase 4** — LumenID + BrightStatus integration
- **Phase 5** — MFA, admin UI, hardening

## License

TBD
