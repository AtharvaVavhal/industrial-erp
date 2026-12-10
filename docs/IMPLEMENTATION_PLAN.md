# Implementation plan

## Phase 1 - Foundation (done 2026-12-08)
Scaffolds, schema (Flyway V1-V4), environment config, documents, compile verification.

## Phase 2 - Backend (done 2026-12-08)
Package `com.industrialerp.masters`: `config`, `controller`, `service`, `repository`, `entity`,
`dto`, `mapper`, `exception`.

### API
| Method and path | Purpose |
|---|---|
| GET, POST `/api/lookups/{type}` | List and add lookup values (`?parentId=` for state, city, sub-category) |
| GET, POST `/api/customers`; GET, PUT, DELETE `/api/customers/{id}` | Customer master, paged search |
| GET, POST `/api/suppliers`; GET, PUT, DELETE `/api/suppliers/{id}` | Supplier master, paged search |
| GET, POST `/api/items`; GET, PUT, DELETE `/api/items/{id}` | Item master; body carries `customerIds`, `supplierIds` |
| GET, POST `/api/mappings/customers`; DELETE `/api/mappings/customers/{id}` | Item-customer mapping |
| GET, POST `/api/mappings/suppliers`; DELETE `/api/mappings/suppliers/{id}` | Item-supplier mapping |
| GET `/api/items/options`, `/api/customers/options`, `/api/suppliers/options` | id, code, name for dropdowns |
| GET `/api/dashboard/summary` | Counts and recent entries from the database |

### Contract notes for the frontend
- Lists take `q`, `page`, `size` (max 100) and return `content, page, size, totalElements, totalPages`.
- Item list rows have `customers`/`suppliers` = null; fetch `/api/items/{id}` for the grid rows.
- PUT replaces all fields. For `customerIds`/`supplierIds` only: omitted keeps, `[]` clears.
- Do not send lookup-derived text (`color`, `uom`, `city`, `state`, `country`, `username`,
  `loginBranch`) back on PUT; send the ids, or stale text survives a cleared dropdown.
- `purchaseCost` and `sellingPrice` are returned as strings (`"4.50"`); keep them as strings.
- Errors are problem details (`status`, `detail`, and `errors` per field on validation).
- Lookup values can be listed and added, not edited or deleted.

## Phase 3 - Frontend (done 2026-12-08)
Dashboard and the three masters (list, add, view, edit, delete). Both mappings are edited inside the
Item form and saved with the item; there are no separate mapping screens (the `/api/mappings/*`
endpoints are not used by the UI). Field lists live in `frontend/src/masters.ts`.

## Phase 4 - Acceptance (done 2026-12-08)
Requirement comparison, unsaved-changes prompt, outage and restart checks, README.

## Phase 5 - Authentication (done 2026-12-10)
Spring Security session login, `ADMIN` and `VIEWER` roles, `user_account` table (`V5`), CSRF
protection. `POST /api/auth/login` (form fields `username`, `password`), `POST /api/auth/logout`,
`GET /api/auth/me`. Every other `/api` call needs a session; all non-GET calls need `ADMIN`.

## Excel import (done 2026-12-10)
Import and template endpoints per master; rules in `README.md`.

## Phase 6 - Concurrent edits (done 2026-12-10)
`version` column on the three masters (`V6`). Responses carry `version`, and `PUT` must send it
back: missing is 400, outdated is 409. Changing an item's mappings, including through
`/api/mappings/*`, raises the item's version.
