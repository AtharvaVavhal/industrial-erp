# Dropdown and lookup audit (2026-12-08)

Audited at `b4c4cc2` without changes; the approved usability fixes and demo values were then applied.
This document shows the state after them.

**Result:** no dropdown is missing or wrong on the evidence available. 18 requested fields PASS and 6 need
mentor confirmation.

## Basis

The problem statement has no written rule about dropdowns. Two kinds of evidence were used:

- **Screenshot (image7):** *Manufacturer Name* is a dropdown; *Material*, HSN Code, GST Rate and the prices
  are text boxes. The mapping Code and Name are dropdowns. The top of the item form is cut off.
- **Schema:** a column with a matching `...Id` column implies a lookup. `ItemType`, `ItemSubType`,
  `Material` and `RawMaterial` are plain `varchar` with no id column.

## Fields

Every dropdown below is optional, database-driven, has a **+** button, and uses
`GET`/`POST /api/lookups/{type}`. Values are those in your database now.

| Module | Field | Current input | Recommended | Database source (`type`) | Available values | Status |
|---|---|---|---|---|---|---|
| Item | Item Type | Text | Keep text until confirmed | `item_master.item_type` | free text (none stored) | NEEDS MENTOR CONFIRMATION |
| Item | Item Sub Type | Text | Keep text until confirmed | `item_master.item_sub_type` | free text (none stored) | NEEDS MENTOR CONFIRMATION |
| Item | Material | Text | Text (as in screenshot) | `item_master.material` | free text: Mild Steel, Stainless Steel | PASS |
| Item | Raw Material | Text | Keep text until confirmed | `item_master.raw_material` | free text (none stored) | NEEDS MENTOR CONFIRMATION |
| Item | Category | Dropdown | Dropdown | `category` (categories) | Demo Fasteners | PASS |
| Item | Sub Category | Dependent dropdown | Same | `sub_category` (sub-categories) | Bolts, Nuts, Washers (under Demo Fasteners) | PASS |
| Item | Manufacturer Name | Dropdown | Dropdown | `manufacturer` (manufacturers) | Demo Manufacturer | PASS |
| Item | Colour | Dropdown | Dropdown | `colour` (colours) | Black, Demo Silver, Grey, Silver, White | PASS |
| Item | Unit (UOM) | Dropdown | Dropdown | `unit` (units) | 10 units, below | PASS |
| Item | Login Branch | Dropdown | Dropdown | `branch` (branches) | Demo Branch | PASS |
| Item | Username (label "User") | Dropdown | Confirm: pick, or leave for a login system | `app_user` (users) | none | NEEDS MENTOR CONFIRMATION |
| Customer | Customer Type | Dropdown | Dropdown | `customer_type` (customer-types) | Demo Dealer, Direct Customer, Distributor, Manufacturer, Retailer | PASS |
| Customer | Country | Dropdown | Dropdown | `country` (countries) | India | PASS |
| Customer | State | Dependent dropdown | Same | `state` (states) | 36 | PASS |
| Customer | City | Dependent dropdown | Same | `city` (cities) | Mumbai, Nashik, Pune; Ahmedabad, Rajkot | PASS |
| Customer | Login Branch | Dropdown | Dropdown | `branch` (branches) | Demo Branch | PASS |
| Customer | Username (label "Login User") | Dropdown | As for Item | `app_user` (users) | none | NEEDS MENTOR CONFIRMATION |
| Customer | Consignee | Dropdown | Dropdown | `consignee` (consignees) | Demo Consignee | PASS |
| Supplier | Supplier Type | Dropdown | Dropdown | `supplier_type` (supplier-types) | Demo Vendor, Distributor, Manufacturer, Raw Material Supplier | PASS |
| Supplier | Country | Dropdown | Dropdown | `country` (countries) | India | PASS |
| Supplier | State | Dependent dropdown | Same | `state` (states) | 36 | PASS |
| Supplier | City | Dependent dropdown | Same | `city` (cities) | Mumbai, Nashik, Pune; Ahmedabad, Rajkot | PASS |
| Supplier | Login Branch | Dropdown | Dropdown | `branch` (branches) | Demo Branch | PASS |
| Supplier | Username (label "Login User") | Dropdown | As for Item | `app_user` (users) | none | NEEDS MENTOR CONFIRMATION |

Mapping dropdowns (both PASS): **Select Code** and **Select Name**, fed by `GET /api/customers/options` or
`/api/suppliers/options` (currently DEMO-CUST-001/002 and DEMO-SUPP-001/002). *Is Supplier / Is Customer*
is a radio choice.

## Totals

- **Dropdown controls:** 22 (Item 7, Customer 7, Supplier 6, mapping 2).
- **Lookup tables:** 13.
- **Missing dropdowns:** none confirmed. Candidates pending confirmation: Item Type, Item Sub Type, Raw Material.
- **Hardcoded business values:** none in the frontend or API. Only the two mapping types and placeholder text
  are fixed. Migration `V4` seeds India, 36 states/UTs and 10 units into the database.

### All current values

| Table | Count | Values |
|---|---|---|
| country | 1 | India |
| state | 36 | Indian states and union territories (`V4__seed_reference_data.sql`) |
| unit | 10 | Box, Gram, Kg, Litre, Metre, Millimetre, Nos, Set, Square Metre, Tonne |
| city | 5 | Maharashtra: Mumbai, Nashik, Pune. Gujarat: Ahmedabad, Rajkot |
| category, manufacturer, branch | 1 each | Demo Fasteners, Demo Manufacturer, Demo Branch |
| sub_category | 3 | Bolts, Nuts, Washers |
| colour | 5 | Black, Demo Silver, Grey, Silver, White |
| customer_type | 5 | Demo Dealer, Direct Customer, Distributor, Manufacturer, Retailer |
| supplier_type | 4 | Demo Vendor, Distributor, Manufacturer, Raw Material Supplier |
| consignee | 1 | Demo Consignee |
| app_user | 0 | none (no usernames are invented) |

## Dependencies

- **Country > State > City** and **Category > Sub Category:** PASS. Children are disabled until the parent is
  chosen, are cleared when it changes, and the API rejects mismatched pairs with 400.
- **Item Type > Item Sub Type:** not supported, and the source gives no ids for it.
- The database does not enforce parent-child consistency itself; the service does (already documented).

## Changes made

| Observation | Fix |
|---|---|
| Half-typed child value stayed open when its parent changed | The control restarts when the parent changes. A slow add is not selected under the new parent. |
| Blank value did nothing | "Enter a name for the new ..." is shown and cleared on typing. |
| No loading or empty states | `Loading…`, `No values yet, use + to add` and `Could not load values`; mapping lists show `Loading…`. |
| Escape lost keyboard focus | Focus returns to **+** (also after **×**). |

Demo values are added by `scripts/demo-data.sh load`, never by a migration. They are illustrative, **not
official company master data**. Only the demo masters carry a `DEMO-` code; most of these dropdown values
have plain names.

## Test results

| Check | Result |
|---|---|
| Original dropdown audit checks | 169/169 |
| Checks for the new behaviour and seeded values | 103/103 |
| `./mvnw test` | 13/13 |
| `scripts/smoke-test.py` | 61/61 |
| `e2e` browser suite | 27/27, no console errors |
| `npm run build`, `npm run lint` | pass |

The browser checks ran three times in a row with the same result, against the project database; temporary
values were prefixed `ZZDD` and removed. Seed scripts, rehearsed in rolled-back transactions: repeat loads
add nothing, remove clears all demo data, and values used by another record are kept. Existing demo masters
and mappings are unchanged.

## Remaining limitations

- `demo-data.sh remove` matches dropdown values by name, so an unused value typed by hand with the same
  name is removed too.
- Colour offers both `Silver` and the earlier `Demo Silver`; the existing demo items use `Demo Silver`.
- The new-value box has no length limit; the server's message appears after submitting.
- After a successful add, keyboard focus is not returned to **+**.
- Dropdown values still cannot be renamed or deleted in the application.
- Username lists are empty.

## Open questions for the mentor

1. Should Item Type, Item Sub Type or Raw Material be dropdowns? They are text for now.
2. Should Username be picked by hand, or left for a future login system?
