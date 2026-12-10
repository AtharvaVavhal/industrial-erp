# Requirements

Source: `problem-statement.docx`, "Item Master OR Customer and Supplier Master Mapping".
It contains headings, nine screenshots (`reference/image1-9.png`) and one written rule.

## Modules
1. Item Master  2. Customer Master  3. Supplier Master
4. Item-Customer Mapping  5. Item-Supplier Mapping  6. Dashboard

Modules 4 and 5 are both mandatory (project instruction; the document's title says "OR").
The Dashboard comes from the project brief; the document does not describe it.

## Mapping UI (reference/image7-9.png)
Inside the Item Master form, section "Select Type & Add Supplier/Customer to List":
- Radio choice: Is Supplier / Is Customer
- "Select Code" and "Select Name" dropdowns (keep them in sync)
- **Add** puts the selection in the grid below (the document's written rule)
- Grid: S.No, Code, Name, Action (Delete)
- **Save** persists the item with its mappings; **Clear** resets the form
- Item fields visible in the screenshots: Material, Manufacturer Name (dropdown), HSN Code,
  GST Rate (default 0), Purchase Cost (default 0), Selling Price. The top of the form is cut off.

Names repeat in the reference data, so name is not unique and options must also show the code.
Example codes: suppliers `SMSP0001`, customers `SMCX0002`.

## Rules
- Codes: required, trimmed, unique ignoring case.
- Names: required.
- Blank: a value made only of spaces or invisible characters (non-breaking space, zero-width space and
  the like) counts as empty. Spaces are trimmed from both ends; other Unicode text is kept.
- Email: optional; `name@domain` with no spaces, doubled or edge dots. A domain without a dot is accepted.
  Quoted local parts and IP-address domains are not.
- Purchase cost and selling price: exact to `DECIMAL(20,2)`. API responses carry them as strings
  (`"4.50"`) so that browsers do not round them.
- Ids must be whole numbers that exist; anything else is HTTP 400.
- GST rate 0-100; prices not negative.
- A pair can be mapped once. Deleting an item removes its mappings;
  a mapped customer or supplier cannot be deleted (API returns 409).

## Field traceability
All columns in the screenshots exist: Item 25, Customer 28, Supplier 27.

### item_master (source dbo.ItemMaster)
| Source | Column | Source | Column |
|---|---|---|---|
| ID | id | ItemCode | item_code |
| ItemName | item_name | Material | material |
| ItemType | item_type | ItemSubType | item_sub_type |
| Color | color | UOM | uom |
| HSNCODE | hsn_code | GSTRate | gst_rate |
| PurchaseCost | purchase_cost | SellingPrice | selling_price |
| Username | username | LoginBranch | login_branch |
| SystEmentryDate | system_entry_date | RawMaterial | raw_material |
| SubCategoryId | sub_category_id | ManufacturerId | manufacturer_id |
| ColourId | colour_id | UnitId | unit_id |
| UserId | user_id | BranchId | branch_id |
| CategoryId | category_id | DrawingNo | drawing_no |
| Specification | specification | | |

### customer_master (source dbo.CustomerMaster)
| Source | Column | Source | Column |
|---|---|---|---|
| Id | id | CustCode | cust_code |
| CustName | cust_name | ContactPerson | contact_person |
| Branch | branch | Address1 | address1 |
| Address2 | address2 | City | city |
| State | state | PinCode | pin_code |
| Country | country | EmailID | email_id |
| Telephone | telephone | Mobile | mobile |
| Fax | fax | Website | website |
| GSTIN | gstin | Remarks | remarks |
| Username | username | LoginBranch | login_branch |
| SystEmentryDate | system_entry_date | CustomerTypeId | customer_type_id |
| CityId | city_id | StateId | state_id |
| CountryId | country_id | BranchId | branch_id |
| LoginUserId | login_user_id | ConsigneeId | consignee_id |

### supplier_master (source dbo.SupplierMaster)
| Source | Column | Source | Column |
|---|---|---|---|
| Id | id | SuppCode | supp_code |
| SuppName | supp_name | ContactPerson | contact_person |
| Branch | branch | Address1 | address1 |
| Address2 | address2 | City | city |
| State | state | PinCode | pin_code |
| Country | country | EmailID | email_id |
| Telephone | telephone | Mobile | mobile |
| Fax | fax | Website | website |
| GSTIN | gstin | Remarks | remarks |
| Username | username | LoginBranch | login_branch |
| SystEmentryDate | system_entry_date | supptypeid | supp_type_id |
| CountryId | country_id | StateId | state_id |
| CityId | city_id | BranchId | branch_id |
| LoginUserId | login_user_id | | |

## Deliberate deviations from the source (SQL Server)
| Source | Here | Reason |
|---|---|---|
| ItemMaster key is (ID, ItemCode) | PK `id`, unique `item_code` | Simple FKs. Stricter than the source: its composite key alone would allow one ItemCode under several IDs |
| `varchar(max)` | Bounded `VARCHAR`; `TEXT` for remarks | MySQL cannot uniquely index TEXT |
| ItemName, and customer and supplier code and name, nullable (ItemCode is already `NOT NULL`) | `NOT NULL` | Needed to identify records |
| SystEmentryDate nullable | Server default, `NOT NULL` | Set by the system |
| Supplier PinCode/Telephone/Mobile `numeric(6/18/10,0)` | Digit strings with CHECK, same max length | Keeps leading zeros |
| Supplier `*Id` columns have no FK | Foreign keys added | Referential integrity |

## Assumptions and decisions (1, 4 and 5 confirmed 2026-12-08)
1. **Lookup tables.** The document names FK columns but not their tables. Added: country, state, city,
   branch, app_user, category, sub_category, manufacturer, colour, unit, customer_type,
   supplier_type, consignee. V4 seeds India, its states/UTs and common units; the rest start empty.
2. **Text + FK pairs** (Color/ColourId, UOM/UnitId, City/CityId, State/StateId, Country/CountryId,
   Branch or LoginBranch/BranchId, Username/UserId or LoginUserId): both kept; the service fills
   the text from the selected lookup. Exception: a typed customer/supplier `Branch` is kept.
   An empty `Branch` is filled with the Login Branch name, and that copy follows later Login Branch
   changes. A typed `Branch` identical to the Login Branch name is treated as such a copy.
3. **Audit columns** (username, login branch, user ids) stay empty unless supplied; they are not
   filled from the signed-in account. Login (administrator and read-only viewer) was added on
   2026-12-10 at the project owner's request and is not part of the problem statement.
4. **Codes** are typed by the user. Auto-numbering is not built.
5. **One item can have both customers and suppliers.** (image9 greys out the other radio button;
   we deliberately do not copy that restriction.)

6. **Excel import** (added 2026-12-10 at the project owner's request; not part of the problem
   statement) adds new records only, saves a whole file or nothing, and never creates dropdown values.
   `ID` and `System Entry Date` are server-assigned and not imported.

## Differences from the reference screenshots
- image7/8 show **Save** faded while the grid is empty and image9 shows it solid. We allow saving an
  item with no mappings (all mappings can be removed). Confirm if at least one should be required.
- One grid with a Type column holds both kinds (the original shows one kind at a time).
- The name dropdown shows "Name (code)" because names repeat.

## Open questions for the mentor
The problem statement does not settle these. See `VALIDATION_AUDIT.md`.
1. Should Item Name and the customer and supplier code and name stay mandatory? The source allows NULL.
2. Must an item have at least one customer or supplier mapping before it can be saved?
3. Should PIN, telephone and mobile follow one format for customers and suppliers? The source types
   differ (`varchar(20)` against `numeric`).
4. Are format checks wanted for GSTIN, HSN, PIN and mobile?
