# Implementation plan

## Phase 1 - Foundation (done 2026-12-08)
Scaffolds, schema (Flyway V1-V4), environment config, documents, compile verification.

## Phase 2 - Backend (about 45 min)
Package `com.industrialerp.masters`: `config`, `controller`, `service`, `repository`, `entity`,
`dto`, `mapper`, `exception`.

| Order | Work |
|---|---|
| 1 | Exception handling: 400 validation, 404 not found, 409 duplicate or in use |
| 2 | Lookup entities and API |
| 3 | Customer and Supplier CRUD |
| 4 | Item CRUD with mappings saved in one transaction |
| 5 | Mapping and dashboard endpoints |
| 6 | Integration tests: duplicate code, duplicate mapping, rollback, delete in use |

### API
| Method and path | Purpose |
|---|---|
| GET, POST `/api/lookups/{type}` | List and add lookup values (`?parentId=` for state, city, sub-category) |
| GET, POST `/api/customers`; GET, PUT, DELETE `/api/customers/{id}` | Customer master, paged search |
| GET, POST `/api/suppliers`; GET, PUT, DELETE `/api/suppliers/{id}` | Supplier master, paged search |
| GET, POST `/api/items`; GET, PUT, DELETE `/api/items/{id}` | Item master; body carries `customerIds`, `supplierIds` |
| GET, POST `/api/mappings/customers`; DELETE `/api/mappings/customers/{id}` | Item-customer mapping |
| GET, POST `/api/mappings/suppliers`; DELETE `/api/mappings/suppliers/{id}` | Item-supplier mapping |
| GET `/api/dashboard/summary` | Counts and recent entries from the database |

## Phase 3 - Frontend (about 45 min)
API client and shared table/form components; Customer and Supplier screens; Item form with the
mapping section (see REQUIREMENTS.md); mapping screens; dashboard.

## Phase 4 - Verification (about 15 min)
End-to-end pass against MySQL, build and lint, Swagger review.

## If time runs short
Cut polish first (sorting, dashboard extras). Never cut either mapping or any master field.
