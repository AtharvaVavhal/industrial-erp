# Field-level validation audit (2026-12-08)

The audit ran first without changing anything. The approved corrections (V1-V5 and two statements in
`REQUIREMENTS.md`) were then applied. Field tables show the state **after** the corrections.

## Verdict

**No known failures or layer mismatches in the 80 fields. Full compliance is not claimed:** 11 fields
depend on questions the problem statement does not answer.

| Result | Before | After | Item | Customer | Supplier |
|---|---|---|---|---|---|
| PASS | 62 | 69 | 24 | 23 | 22 |
| FAIL | 2 | 0 | 0 | 0 | 0 |
| MISMATCH | 5 | 0 | 0 | 0 | 0 |
| NEEDS MENTOR CONFIRMATION | 11 | 11 | 1 | 5 | 5 |
| **Fields audited** | **80** | **80** | **25** | **28** | **27** |

PASS means: present in the source and in MySQL, type correct or documented as a deviation, save, read-back
and limits verified, and the layers agree. It does not mean the value's *format* is checked (see
"Recommended business validations").

## Corrections applied

| # | Defect | Resolution |
|---|---|---|
| V1 | Large amounts rounded on edit | API returns Purchase Cost and Selling Price as exact strings; Java keeps `BigDecimal`. |
| V2 | Invisible-only values accepted | One blank rule in `Text.java` and `validation.ts`; the two agree on every Unicode code point. |
| V3 | Form and server email rules differed | One shared pattern. They differ only for characters newer than Java 17's Unicode tables, which the server rejects with the normal field error. |
| V4 | Auto-filled Branch went stale | The copy follows Login Branch (and clears with it). A typed Branch is never replaced. Rows saved earlier are not rewritten. |
| V5 | Fractional ids truncated | Rejected with 400 naming the field (`1.0` too). |
| Docs | Two wrong statements about source keys | Corrected in `REQUIREMENTS.md`. |

Not part of the approved scope and unchanged: V6, V7 (non-numeric amounts still give a generic 400), V8,
and the database gaps listed below. The mapping buttons are labelled **Add** and **Delete** again.

## Scope and basis

- Source: `problem-statement.docx` and `reference/image1-9.png`. Its only written rule is that Add binds
  the selection to the grid. **It states no mandatory field and no format rule.** The schema screenshots
  give types and nullability; anything below the visible columns (constraints under "Keys") is not shown.
- First pass: backend at `25d11ec`, frontend copied while the UI redesign was in progress. After the
  corrections: re-run on the integrated tree on top of the committed redesign (`901142a`).

## Mandatory fields

| Field | Source schema | Our DB | Basis for "required" |
|---|---|---|---|
| `id` (all three) | NOT NULL, PK | auto-increment | Source; generated |
| Item Code | NOT NULL (part of PK) | NOT NULL, unique | **Source schema** |
| Item Name | NULL | NOT NULL | Our decision |
| Customer Code, Customer Name | NULL | NOT NULL | Our decision |
| Supplier Code, Supplier Name | NULL | NOT NULL | Our decision |
| `system_entry_date` (all three) | NULL | NOT NULL, default now | Our decision; generated |

- Only **one** of the six starred fields is required by the source. The other five are documented in
  `REQUIREMENTS.md` ("Needed to identify records"). They are sensible, but are not industry requirements.
- No additional field is mandatory according to the source.
- No field is wrongly optional according to the source.
- Code uniqueness is a project requirement (`CLAUDE.md`). The source screenshots do not show it.

## Field tables

Abbreviations: "max" = source `varchar(max)`, so our length limit is our own decision. "opt" = optional in
that layer. "NN" = NOT NULL.

### Item Master (25)

| Field | Original Requirement | Database | Backend | Frontend | Required/Optional | Result |
|---|---|---|---|---|---|---|
| ID | int NN, PK | int auto | generated; client value ignored | not editable | Generated | PASS |
| ItemCode | varchar(255) NN | varchar(255) NN, unique, CHECK | NotBlank, 255 | *, 255 | Required (source) | PASS (V2 fixed) |
| ItemName | max, NULL | varchar(255) NN | NotBlank, 255 | *, 255 | Required (ours) | NEEDS MENTOR CONFIRMATION |
| Material | max, NULL | varchar(255) | 255 | 255 | Optional | PASS |
| ItemType | max, NULL | varchar(100) | 100 | 100 | Optional | PASS |
| ItemSubType | max, NULL | varchar(100) | 100 | 100 | Optional | PASS |
| Color | max, NULL | varchar(100) | 100; from ColourId | via Colour dropdown | Optional, derived | PASS |
| UOM | varchar(255), NULL | varchar(255) | 255; from UnitId | via Unit dropdown | Optional, derived | PASS |
| HSNCODE | varchar(255), NULL | varchar(255) | 255, any text | 255, any text | Optional | PASS |
| GSTRate | decimal(20,2), NULL | decimal(20,2), CHECK 0-100 | 0-100, 2 dp | same, default 0 | Optional | PASS |
| PurchaseCost | decimal(20,2), NULL | decimal(20,2), CHECK >= 0 | >= 0, 18+2 digits | same, default 0 | Optional | PASS (V1 fixed) |
| SellingPrice | decimal(20,2), NULL | decimal(20,2), CHECK >= 0 | >= 0, 18+2 digits | same | Optional | PASS (V1 fixed) |
| Username | max, NULL | varchar(100) | 100; from UserId | via User dropdown | Optional, derived | PASS |
| LoginBranch | max, NULL | varchar(150) | 150; from BranchId | via Login Branch | Optional, derived | PASS |
| SystEmentryDate | datetime, NULL | datetime NN default | generated, never updated | shown only | Generated | PASS |
| RawMaterial | varchar(50), NULL | varchar(50) | 50 | 50 | Optional | PASS |
| SubCategoryId | int FK, NULL | int FK | exists; must match category | dependent dropdown | Optional | PASS |
| ManufacturerId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| ColourId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| UnitId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| UserId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| BranchId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| CategoryId | int FK, NULL | int FK | exists; filled from sub-category | dropdown | Optional | PASS |
| DrawingNo | varchar(50), NULL | varchar(50) | 50 | 50 | Optional | PASS |
| Specification | varchar(500), NULL | varchar(500) | 500 | 500 | Optional | PASS |

### Customer Master (28)

| Field | Original Requirement | Database | Backend | Frontend | Required/Optional | Result |
|---|---|---|---|---|---|---|
| Id | int NN, PK | int auto | generated | not editable | Generated | PASS |
| CustCode | max, NULL | varchar(255) NN, unique, CHECK | NotBlank, 255 | *, 255 | Required (ours) | NEEDS MENTOR CONFIRMATION |
| CustName | max, NULL | varchar(255) NN | NotBlank, 255 | *, 255 | Required (ours) | NEEDS MENTOR CONFIRMATION |
| ContactPerson | max, NULL | varchar(255) | 255 | 255 | Optional | PASS |
| Branch | max, NULL | varchar(150) | 150 | 150 | Optional | PASS (V4 fixed) |
| Address1 | max, NULL | varchar(500) | 500 | 500 | Optional | PASS |
| Address2 | max, NULL | varchar(500) | 500 | 500 | Optional | PASS |
| City | max, NULL | varchar(100) | 100; from CityId | via dropdown | Optional, derived | PASS |
| State | max, NULL | varchar(100) | 100; from StateId | via dropdown | Optional, derived | PASS |
| PinCode | varchar(20), NULL | varchar(20) | 20, any text | 20, any text | Optional | NEEDS MENTOR CONFIRMATION (format) |
| Country | max, NULL | varchar(100) | 100; from CountryId | via dropdown | Optional, derived | PASS |
| EmailID | max, NULL | varchar(255) | email pattern, 255 | same pattern, 255 | Optional | PASS (V3 fixed) |
| Telephone | varchar(20), NULL | varchar(20) | 20, any text | 20, any text | Optional | NEEDS MENTOR CONFIRMATION (format) |
| Mobile | varchar(20), NULL | varchar(20) | 20, any text | 20, any text | Optional | NEEDS MENTOR CONFIRMATION (format) |
| Fax | max, NULL | varchar(50) | 50 | 50 | Optional | PASS |
| Website | max, NULL | varchar(255) | 255, any text | 255, any text | Optional | PASS |
| GSTIN | max, NULL | varchar(20) | 20, any text | 20, any text | Optional | PASS |
| Remarks | max, NULL | text | 5000 | 5000 | Optional | PASS |
| Username | max, NULL | varchar(100) | 100; from LoginUserId | via Login User | Optional, derived | PASS |
| LoginBranch | max, NULL | varchar(150) | 150; from BranchId | via Login Branch | Optional, derived | PASS |
| SystEmentryDate | datetime, NULL | datetime NN default | generated | shown only | Generated | PASS |
| CustomerTypeId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| CityId | int FK, NULL | int FK | exists; must match state | dependent dropdown | Optional | PASS |
| StateId | int FK, NULL | int FK | exists; must match country | dependent dropdown | Optional | PASS |
| CountryId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| BranchId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| LoginUserId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |
| ConsigneeId | int FK, NULL | int FK | exists | dropdown | Optional | PASS |

### Supplier Master (27)

| Field | Original Requirement | Database | Backend | Frontend | Required/Optional | Result |
|---|---|---|---|---|---|---|
| Id | int NN, PK | int auto | generated | not editable | Generated | PASS |
| SuppCode | max, NULL | varchar(255) NN, unique, CHECK | NotBlank, 255 | *, 255 | Required (ours) | NEEDS MENTOR CONFIRMATION |
| SuppName | max, NULL | varchar(255) NN | NotBlank, 255 | *, 255 | Required (ours) | NEEDS MENTOR CONFIRMATION |
| ContactPerson | max, NULL | varchar(255) | 255 | 255 | Optional | PASS |
| Branch | max, NULL | varchar(150) | 150 | 150 | Optional | PASS (V4 fixed) |
| Address1 | max, NULL | varchar(500) | 500 | 500 | Optional | PASS |
| Address2 | max, NULL | varchar(500) | 500 | 500 | Optional | PASS |
| City | max, NULL | varchar(100) | 100; from CityId | via dropdown | Optional, derived | PASS |
| State | max, NULL | varchar(100) | 100; from StateId | via dropdown | Optional, derived | PASS |
| PinCode | numeric(6,0), NULL | varchar(6), digit CHECK | 1-6 digits | 1-6 digits | Optional | NEEDS MENTOR CONFIRMATION (exactly 6?) |
| Country | max, NULL | varchar(100) | 100; from CountryId | via dropdown | Optional, derived | PASS |
| EmailID | max, NULL | varchar(255) | email pattern, 255 | same pattern, 255 | Optional | PASS (V3 fixed) |
| Telephone | numeric(18,0), NULL | varchar(18), digit CHECK | 1-18 digits | 1-18 digits | Optional | NEEDS MENTOR CONFIRMATION (no `+`, `-`) |
| Mobile | numeric(10,0), NULL | varchar(10), digit CHECK | 1-10 digits | 1-10 digits | Optional | NEEDS MENTOR CONFIRMATION (exactly 10?) |
| Fax | max, NULL | varchar(50) | 50 | 50 | Optional | PASS |
| Website | max, NULL | varchar(255) | 255, any text | 255, any text | Optional | PASS |
| GSTIN | max, NULL | varchar(20) | 20, any text | 20, any text | Optional | PASS |
| Remarks | max, NULL | text | 5000 | 5000 | Optional | PASS |
| Username | max, NULL | varchar(100) | 100; from LoginUserId | via Login User | Optional, derived | PASS |
| LoginBranch | max, NULL | varchar(150) | 150; from BranchId | via Login Branch | Optional, derived | PASS |
| SystEmentryDate | datetime, NULL | datetime NN default | generated | shown only | Generated | PASS |
| supptypeid | int, NULL (no FK) | int FK | exists | dropdown | Optional | PASS |
| CountryId | int, NULL (no FK) | int FK | exists | dropdown | Optional | PASS |
| StateId | int, NULL (no FK) | int FK | exists; must match country | dependent dropdown | Optional | PASS |
| CityId | int, NULL (no FK) | int FK | exists; must match state | dependent dropdown | Optional | PASS |
| BranchId | int, NULL (no FK) | int FK | exists | dropdown | Optional | PASS |
| LoginUserId | int, NULL (no FK) | int FK | exists | dropdown | Optional | PASS |

## Findings

**Missing fields:** none. **Incorrect mandatory or optional fields:** none provably wrong; see
"Mandatory fields" and the mentor questions.

### Validation inconsistencies (as found before the corrections)

| # | Severity | Finding (reproduced) |
|---|---|---|
| V1 | High impact, narrow range | Editing only an item's name changed `99999999999999.99` to `99999999999999.98` (Purchase Cost and Selling Price), and `12345678901234567.89` to `12345678901234568.00`. No warning. The API returns decimals as JSON numbers and the browser rounds them. `9999999999999.99` survived. GST Rate is not at risk (max 100). |
| V2 | Medium | A code or name made only of a non-breaking space is accepted by the API (201) but rejected by the form. A zero-width-space name is accepted by the API. A zero-width-space code is stopped by the DB and returns a misleading 409 "duplicate value or record in use". |
| V3 | Low | `a..b@c.com`, `.a@c.com`, `a(1)@c.com` pass the form and are rejected by the server (the error is shown on the field). Both layers accept `a@b`. |
| V4 | Low | Choosing a Login Branch with Branch empty copies its name into Branch. Changing Login Branch later keeps the old name in Branch. |
| V5 | Low, API only | A non-integer id is truncated and saved (`branchId: 15.9` stored as 15). |
| V6 | Low | The form rejects `1.` and `.5` for amounts. Inputs silently cut text at the length limit (an 11th mobile digit is dropped). |
| V7 | Low, API only | A non-numeric amount returns 400 "Failed to read request" without naming the field. Unknown JSON properties are ignored. |
| V8 | Info, API only | Free-text City/State/Country without ids is accepted, so the three need not agree. Username and Login Branch text can be supplied without an id. |

### Database mismatches

No column is missing and no type differs from the source beyond the documented deviations. Gaps where the
database is weaker than the application:

- Empty or spaces-only **names** are accepted by direct SQL (codes have a CHECK, names do not).
- A tab-only code is accepted by direct SQL (`TRIM` removes spaces only).
- Sub-category/category and city/state/country consistency is enforced by the service only.
- Code uniqueness ignores accents as well as case (`CAFE` and `CAFÉ` collide).

Documentation errors in `REQUIREMENTS.md`:

- It says the source key `(ID, ItemCode)` gives the "same uniqueness" as unique `item_code`. It does not:
  a composite key would allow the same ItemCode under different IDs. Ours is stricter.
- "Codes and names nullable" is wrong for ItemCode, which the source has as NOT NULL.

## Mapping validation

| Check | Result | Evidence |
|---|---|---|
| At least one mapping required | NEEDS MENTOR CONFIRMATION | No written rule. Save looks faded with an empty grid (image7, 8) and solid with a row (image9). We allow none. |
| Customer and supplier together | PASS (our decision, confirmed) | image9 greys out the other radio; `REQUIREMENTS.md` records that we deliberately differ. |
| Code and name dropdowns in sync | PASS | Both directions; switching type clears both. |
| Duplicate prevention | PASS | Grid message, item save 409, mapping API 409, DB unique key. |
| Invalid mapping rejected | PASS | Unknown item or partner, null, empty body: 400. |
| Removal | PASS | Not persisted until Save; persisted after. |
| Transactional save | PASS | A bad mapping id leaves no new item and does not change an existing one. |
| Persistence after refresh | PASS | Both mappings shown after reload. |
| Delete restrictions | PASS | Mapped customer/supplier: 409 with message (UI checked for supplier, API for both). Deleting an item removes its mappings. |

## Test results

| Suite | Before | After |
|---|---|---|
| Audit API and database assertions | 271 / 0 failed | 306 / 0 failed (former observations are now assertions) |
| Audit browser run, including money round trips | 32 passed, 2 failed (V1) | 34 / 0 failed |
| `./mvnw test` | 8/8 | 13/13 |
| `scripts/smoke-test.py` | 61/61 | 61/61 |
| `e2e` browser suite | 25/25 on `901142a` | 27/27, no console errors |
| `npm run build`, `npm run lint` | pass | pass |

Covered per module: mandatory only; all fields at maximum length; each text field at maximum + 1; missing,
empty and invisible mandatory values; optional fields empty, whitespace and cleared on update; duplicate
codes including 8 concurrent creates; invalid foreign key on every FK field.

Temporary records were removed. Row counts and checksums of every table match the pre-audit baseline.
Auto-increment counters have advanced.

## Recommended business validations (not required by the source; add only if the mentor wants them)

| Field | Currently accepted | Possible rule |
|---|---|---|
| GSTIN | `123`, `!!!!` | 15-character GSTIN pattern |
| PIN code | customer `ABCDE`; supplier `1`, `000000` | 6 digits for India |
| Mobile | customer `abcdef`; supplier `5` | 10 digits |
| HSN code | `ABC`, `1` | 4, 6 or 8 digits |
| Selling price | below purchase cost | warning only |
| Website | `not a url` | URL format |

## Questions for the mentor

1. Should Item Name and the customer and supplier code and name stay mandatory?
2. Must an item have at least one customer or supplier mapping before it can be saved?
3. Should PIN, telephone and mobile follow one format for customers and suppliers? The source types differ
   (`varchar(20)` against `numeric`).
4. Are format checks wanted for GSTIN, HSN, PIN and mobile?
