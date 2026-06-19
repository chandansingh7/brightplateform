# BrightPlateform Admin Console (Phase 10)

React SPA served at `/admin` by BrightGate.

## Development

```bash
# Terminal 1 — BrightGate
./script/run.sh

# Terminal 2 — Vite dev server with API proxy
cd admin-console
npm install
npm run dev
```

Open http://localhost:5173/admin

## Production build (embedded in BrightGate)

```bash
./script/build-admin.sh
# Restart BrightGate, then open http://localhost:8080/admin
```

## Stack

- React 19 + React Router
- Vite 6
- Shared dark theme aligned with the Thymeleaf portal

The Thymeleaf portal at `/portal` remains the full admin UI until feature parity is migrated here.
