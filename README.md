# Industrial ERP - Master Management

Item, Customer and Supplier masters, item-to-customer and item-to-supplier mapping, and a dashboard.
Spring Boot REST API, MySQL, and a React + TypeScript front end.

## Prerequisites

| Tool | Needed | Tested with |
|---|---|---|
| JDK | 17 or newer | 17.0.18 |
| MySQL server and `mysql` client | 8.0.19 or newer | 9.6.0 |
| Node.js / npm | 20.19+ or 22.12+ | 24.22.1 / 11.6.2 |
| `openssl`, `bash` | for the setup script | macOS |
| Python 3 | only for the API smoke test | |
| Google Chrome | only for the browser tests | |

Maven does not need to be installed; `./mvnw` downloads it on first use.

## Setup (once)

```bash
./scripts/setup-db.sh          # asks for the MySQL root password, writes backend/.env
cd frontend && npm install
```

The script creates the `industrial_erp` database and an `erp_app` user with a random password.
`backend/.env` is git-ignored; do not commit or share it. To configure by hand instead, copy
`backend/.env.example` to `backend/.env`. Tables are created by Flyway when the backend first starts.

## Start

Use two terminals.

```bash
# 1. Backend - http://localhost:8080
cd backend && ./mvnw spring-boot:run

# 2. Frontend - http://localhost:5173
cd frontend && npm run dev
```

- Application: <http://localhost:5173>
- Swagger UI: <http://localhost:8080/swagger-ui.html>

Stop either one with `Ctrl+C`. Data stays in MySQL.

### Optional demo data

Run after the backend has started at least once.

```bash
./scripts/demo-data.sh load     # 3 items, 2 customers, 2 suppliers, 6 mappings, all marked DEMO
./scripts/demo-data.sh remove
```

## Demonstration workflow (about 5 minutes)

1. **Dashboard** - note the five counts, which come from the database.
2. **Customer Master > Add Customer** - code `CUST-001`, any name; pick Country, then State.
   Use **+** beside City to add one. Save.
3. **Supplier Master > Add Supplier** - code `SUPP-001`, any name. Save.
4. **Item Master > Add Item** - code `ITEM-001`, name, unit, GST and prices.
5. In **Select Type & Add Supplier/Customer to List**: choose *Is Supplier*, pick `SUPP-001`
   (the name follows the code), press **Add**. Choose *Is Customer*, pick `CUST-001`, **Add**.
6. Press **Add** for the same customer again to show duplicate prevention. **Save**.
7. Refresh the page, then **View** the item: both mappings are still there.
8. In **Customer Master**, try to delete `CUST-001`: refused because it is mapped.
9. **Edit** the item, remove a mapping, then click *Dashboard* without saving to show the
   unsaved-changes prompt.
10. To clean up, delete the item first, then the customer and supplier.

## Checks

```bash
cd backend && ./mvnw test                    # needs the database; removes its own ZZT- rows
python3 scripts/smoke-test.py                # needs the backend running; removes what it creates
cd frontend && npm run build && npm run lint
```

### Browser end-to-end tests

`e2e/e2e.mjs` drives the real application in headless Chrome (25 scenarios: masters, both mappings,
search and pagination, unsaved-changes prompt, every inline **+** button).

Dependencies: `playwright-core` (installed in `e2e/` only, not part of the app), an installed
Google Chrome (no browser is downloaded), the `mysql` client and `backend/.env` for clean-up.
Both servers must be running and the demo data loaded.

```bash
./scripts/demo-data.sh load
cd e2e && npm install      # once
npm test                   # exit code 0 when everything passes
```

Run it only against a local database: it creates, edits and deletes records prefixed `E2E`.
If a run is interrupted, some `E2E` records may remain. Failure screenshots go to `e2e/artifacts/`.

The backend-unavailable and restart checks done during acceptance were one-off scripts and are not part of this suite.

## Known limitations

- No login or user permissions. "User" and "Login Branch" are plain dropdown values.
- Codes are typed by hand.
- Dropdown values can be added but not renamed or deleted. A value added with **+** is saved at
  once, even if the form is then cancelled.
- Mappings are viewed and changed through each item; there is no separate mapping screen.
- If two people edit the same record, the last save wins.
- The `/api` proxy belongs to the Vite development server. Serving `frontend/dist` elsewhere
  needs the same forwarding.

## Documents

- `docs/REQUIREMENTS.md` - field-by-field traceability to the problem statement and deviations
- `docs/IMPLEMENTATION_PLAN.md` - API summary and phases
- `docs/problem-statement.docx`, `docs/reference/` - original material
- `docs/screenshots/` - current screens at 1440 px wide
