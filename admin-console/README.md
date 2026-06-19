# BrightPlateform Admin Console

Angular 21 SPA using **[Brightrail](https://www.npmjs.com/package/brightrail)** (`npm i brightrail`). Served by BrightGate at `/admin`.

## Development

```bash
# Terminal 1 — BrightGate (API + portal login)
./script/run.sh

# Terminal 2 — Angular dev server (proxies API to :8080)
cd admin-console
npm install
npm start
```

Open **http://localhost:5173/admin/** only for the Angular admin SPA.

Do **not** use port 5173 for `/portal` — portal pages load HTML from BrightGate but CSS lives at `/css/portal.css` on port **8080**. Use **http://localhost:8080/portal/login** for the themed Java portal instead.

## Production (embedded in BrightGate)

```bash
./script/build-admin.sh
# Restart BrightGate, sign in at /portal/login, then open:
# http://localhost:8080/admin
```

## Stack

- Angular 21 (standalone components)
- Brightrail app shell, cards, buttons, badges, alerts
- Thymeleaf portal at `/portal` remains the full admin UI for now
