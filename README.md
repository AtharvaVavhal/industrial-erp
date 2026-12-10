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

Maven does not need to be installed; `./mvnw` downloads Maven 3.10.2 on first use. The first backend
start and `npm install` need an internet connection. MySQL must be running on port 3306 and ports
8080 and 5173 must be free. Setup has been tested on macOS only.

## Setup (once)

```bash
./scripts/setup-db.sh          # asks for the MySQL root password, writes backend/.env
cd frontend && npm install
```

The script creates the `industrial_erp` database and an `erp_app` user with a random password.
`backend/.env` is git-ignored; do not commit or share it. To configure by hand instead, copy
`backend/.env.example` to `backend/.env`. If you change `SERVER_PORT`, also set
`VITE_API_PROXY_TARGET` in `frontend/.env` (see `frontend/.env.example`).

### Database migrations

Nothing to run by hand: Flyway applies `backend/src/main/resources/db/migration/` when the backend
starts. `V1`-`V3` create the tables; `V4` adds India, its 36 states and union territories, and 10 units.
No items, customers or suppliers are created. Applied migrations must not be edited; add a new `V<n>` file.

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

### Signing in

The app asks for a username and password. On first start the backend creates the accounts named in
`backend/.env`: `ADMIN_USERNAME` / `ADMIN_PASSWORD`, and optionally `VIEWER_USERNAME` /
`VIEWER_PASSWORD` (8 characters or more). `scripts/setup-db.sh` generates both. If your `.env` was
created before login was added, add those lines yourself.

- **Administrator:** everything. **Viewer:** read and export only; the server refuses writes.
- Existing accounts are never overwritten. To change a password, delete the row from
  `user_account`, update `.env` and restart the backend.
- Passwords are stored as BCrypt hashes. Sessions last 30 minutes without activity, and writes
  require the CSRF token.
- Over HTTPS set `SESSION_COOKIE_SECURE=true`. Without HTTPS, passwords cross the network in clear
  text, so do not expose this setup beyond your own machine.
- Swagger UI shows the API without signing in. To call it, sign in through the app first.

### Export to Excel

On Item Master, Customer Master or Supplier Master, click **Export Excel** beside **Add**.
The download includes every record matching the current code/name search, across all pages.
Clear the search to export the full master. An empty search result produces a workbook with headings.
Item exports contain **Item Master**, **Customer Mappings** and **Supplier Mappings** worksheets;
the mapping sheets include only the exported items. Other exports contain one master worksheet.

The `.xlsx` files have readable lookup names and IDs, bold headers, column widths, filters and a frozen
header row. Codes, mobile/telephone numbers and PIN codes remain text, including leading zeros.
Amounts retain two decimal places. Excel supports only 15 digits of numeric precision, so amounts
with more than 15 stored digits are exported as exact text to preserve every digit. Text is explicitly
typed as text, including values starting with `=`, `+`, `-` or `@`; no formulas or external links are generated.

The backend generates standard Office Open XML using Java's built-in ZIP support: no additional
application dependencies or database migrations. Endpoints are `GET /api/items/export`,
`/api/customers/export` and `/api/suppliers/export`, each accepting the same `q` search as its list.
The export is buffered in memory for this local demonstration; very large datasets would need a
streaming export. Records exceeding Excel's row or per-cell text limits return an error instead of
silently truncating data.

### Import from Excel

Administrators can click **Import Excel** on any of the three master lists. Use **Download template**
for the headings, or reuse an exported file with new codes.

- Import only **adds** records. A code that already exists, or appears twice in the file, is an error.
- All or nothing: every problem is listed by sheet and row, and nothing is saved until the file is clean.
- Dropdown values are matched by name (ignoring case) and must already exist.
- The item workbook may carry **Customer Mappings** and **Supplier Mappings** sheets (Item Code and
  partner code). Items must be in the same file; partners must already exist.
- `ID` and `System Entry Date` are assigned by the server and are not read from the file. An unknown
  column is rejected rather than ignored. Formulas are rejected; paste them as values.
- `.xlsx` only, up to 5 MB and 2,000 rows per sheet. Format code and phone columns as text so Excel
  keeps leading zeros (the template already does).

Endpoints: `POST /api/{items|customers|suppliers}/import` (multipart field `file`) and
`GET /api/{items|customers|suppliers}/import/template`. Reading uses Apache POI.

### Optional demo data

Run after the backend has started at least once.

```bash
./scripts/demo-data.sh load     # 3 items, 2 customers, 2 suppliers, 6 mappings, dropdown values
./scripts/demo-data.sh remove
```

Demo records carry `DEMO-` codes. The demo dropdown values (cities, sub categories, types, colours,
consignee) are illustrative, not official company master data. `remove` deletes those that are unused,
matching by name. Loading again is safe.

## Demonstration walkthrough (about 5 minutes)

Before you start: both servers running, demo data loaded, and no `CUST-001`, `SUPP-001` or `ITEM-001`
records left from an earlier run.

| Time | Do | Say / show |
|---|---|---|
| 0:00 | Open the **Dashboard** | The five counts and recent items come from the database. |
| 0:30 | **Customer Master > Add Customer**: code `CUST-001`, a name, Country *India*, State *Maharashtra*, City *Pune*; show **+** by adding `Nagpur` if you wish. **Save** | Only code and name are mandatory; State and City depend on the choice above. |
| 1:30 | **Supplier Master > Add Supplier**: code `SUPP-001`, a name. **Save** | Same pattern as customers. |
| 2:00 | **Item Master > Add Item**: code `ITEM-001`, a name, Unit *Nos*, GST `18`, prices | Item fields from the original schema. |
| 2:30 | Under **Select Type & Add Supplier/Customer to List**: *Is Supplier*, code `SUPP-001`, **Add**. Then *Is Customer*, code `CUST-001`, **Add** | The name follows the code. Pick the codes without `DEMO-`. |
| 3:00 | Select `CUST-001` again and press **Add**, then **Save** | Duplicate mappings are refused. |
| 3:30 | Refresh the browser, then **View** `ITEM-001` | Both mappings were stored. |
| 4:00 | **Customer Master**: **Delete** `CUST-001`, confirm, then **Cancel** | A mapped customer cannot be deleted. |
| 4:30 | **Edit** `ITEM-001`, **Delete** one mapping, click **Dashboard**, **Discard changes** | Unsaved changes are protected. |

Afterwards delete `ITEM-001` first, then `CUST-001` and `SUPP-001`. A city added with **+** stays.

## Checks

```bash
cd backend && ./mvnw test                    # needs the database; removes its own ZZT- rows
python3 scripts/smoke-test.py                # needs the backend running; removes what it creates
cd frontend && npm run build && npm run lint
```

### Browser end-to-end tests

`e2e/e2e.mjs` drives the real application in headless Chrome (27 scenarios: masters, both mappings,
search and pagination, unsaved-changes prompt, every inline **+** button, exact money values, validation).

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

Excel verification is covered by `ExcelExportTest` in the backend suite: 105 records per master,
all three item sheets, search, empty exports, exact large amounts, leading zeros and formula-like text.
Its fixtures are rolled back; generated verification workbooks go to `backend/target/export-verification/`.
Import is covered by `ExcelImportTest`.

For a read-only browser download test, using the existing Chrome and `playwright-core` setup above:

```bash
cd e2e && npm run test:export
# Optional alternative app URL:
ERP_WEB_URL=http://127.0.0.1:5174 npm run test:export
```

This also uses Python `openpyxl` as an independent reader (test tooling only; it must already be
installed). Set `ERP_PYTHON=/path/to/python3` if it is installed under a different Python interpreter.
It compares every exported API field and item mapping, checks workbook formatting and
tests loading, success, server/network errors and mobile layout. Downloads and screenshots go to
`e2e/artifacts/excel/`. It reads existing ERP records and does not modify them.

The backend-unavailable and restart checks done during acceptance were one-off scripts and are not part of this suite.

## Known limitations

- Login is basic: no screen to manage accounts or change passwords, no lock-out after failed
  attempts, and sessions end when the backend restarts. "User" and "Login Branch" on the masters are
  plain dropdown values, not the signed-in account.
- Codes are typed by hand.
- Dropdown values can be added but not renamed or deleted. A value added with **+** is saved at
  once, even if the form is then cancelled.
- Mappings are changed through each item; there is no separate mapping screen. A customer's or
  supplier's **View** page lists the items mapped to it.
- If two people edit the same record, the second save is refused and has to be redone after
  reloading; changes are not merged. Delete does not check the version.
- GSTIN, HSN, fax and website are free text; customer PIN, telephone and mobile are too. Supplier PIN,
  telephone and mobile accept digits only, with a maximum length and no minimum.
- Amount fields reject `1.`, `.5` and thousands separators. Text beyond a field's limit is cut off while typing,
  except supplier PIN, telephone and mobile, where extra digits are rejected with a message.
- Direct API calls only: a non-numeric amount returns a generic 400, unknown properties are ignored, and
  free-text city, state, country, user or login branch is accepted without an id.
- Direct SQL only: blank names and mismatched category or city/state pairs are not blocked by the database.
- The `/api` proxy belongs to the Vite development server. Serving `frontend/dist` elsewhere
  needs the same forwarding.

## Documents

- `docs/HANDOVER.md` - handover checklist, status and open questions
- `docs/REQUIREMENTS.md` - field-by-field traceability to the problem statement and deviations
- `docs/VALIDATION_AUDIT.md` - validation rules per field and test evidence
- `docs/IMPLEMENTATION_PLAN.md` - API summary and phases
- `docs/problem-statement.docx`, `docs/reference/` - original material
- `docs/screenshots/` - current screens at 1440 px wide
