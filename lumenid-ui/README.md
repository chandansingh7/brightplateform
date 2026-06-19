# @brightsso/lumenid-ui

React components for BrightGate Universal Login and future BrightGate Console SPA.

## Status

Phase 10 scaffold. The production login page is still served by BrightGate Thymeleaf templates (`/login`), with tenant branding and home-realm discovery. This package is the starting point for a React-based Universal Login.

## Components

- `LoginForm` — branded email/password/passkey shell with optional IdP hint callback

## Develop

```bash
cd lumenid-ui
npm install
npm test
npm run build
```

## Integration (planned)

Mount `LoginForm` in a future `/login/react` route or external SPA, wired to existing BrightGate endpoints:

- `POST /login`
- `POST /webauthn/authenticate/*`
- `GET /login/idp-hint?email=`
