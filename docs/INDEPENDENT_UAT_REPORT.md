# Independent UAT Report: Industrial ERP Master Management

Date: 2026-12-08 · Commit tested: `a73b2a5` · Tester: Claude (independent acceptance test)

## 1. Executive summary

**Verdict: CONDITIONALLY ACCEPTED** as an MVP / demonstration build. **Not production ready.**

- All 80 columns of the three source tables are accounted for. The one written rule (Add puts the row in the grid) works.
- Server validation and all-or-nothing saving held in every negative test run.
- Defects: **0 P0, 1 P1, 3 P2, 11 P3**.
- Worst: a second save of the same item silently deletes another person's mapping (DEF-01). Pressing Enter on a mapping dropdown saves the item without the mapping (DEF-02).

Do these before any demo:

1. Run the cleanup SQL in Appendix A. 13 `ZZUAT` dropdown values from this test are still visible.
2. Free disk space. The Mac volume showed 100% used (294 to 590 MB free).
3. Fix DEF-02, or use the mouse and the **Add** button only.

## 2. Application overview

- Modules: Dashboard; Item, Customer and Supplier masters; item-to-customer and item-to-supplier mapping inside the item form; inline **+** creation of dropdown values.
- Stack: React + TypeScript + Vite + Tailwind, Spring Boot REST API, MySQL with Flyway V1 to V4.
- 22 dropdowns (20 lookup + 2 mapping selectors), 20 **+** buttons, 13 lookup tables, 27 API operations.

## 3. Testing environment

| Item | Value |
|---|---|
| Machine | MacBook Air, frontend `localhost:5173` (Vite dev server), backend `localhost:8080` |
| Browser | Built-in browser of the Claude desktop app (Chromium) |
| Screen sizes | 1440×900, 1366×768, 1024×600 |

Method (column "How" in section 5):

- **UI**: the live application. Core workflows used real mouse and keyboard; bulk dropdown, navigation and validation sweeps were scripted in the page.
- **API**: direct HTTP calls. Some test setup records were also created this way.
- **Code**: source and config reading only.
- Slow and server-down states were simulated inside the page. The servers were never stopped.

Not done: automated test suites, build and lint (disk), clean install, Chrome/Safari/Firefox, load test, git history secret scan (blocked by a tool permission).

No source code or schema was changed and nothing was committed. DEMO records and mappings match the pre-test baseline.

## 4. Original requirement compliance

Source: `docs/problem-statement.docx`, `docs/reference/image1-9.png`.

| # | Requirement | Source | Result | Note |
|---|---|---|---|---|
| R1 | ItemMaster, 25 columns | image1-2 | Met | 19 inputs. ID and entry date automatic. Color, UOM, Username, LoginBranch filled from dropdowns |
| R2 | CustomerMaster, 28 columns | image3-4 | Met | 21 inputs. City, State, Country, Username, LoginBranch filled from dropdowns |
| R3 | SupplierMaster, 27 columns | image5-6 | Met | 20 inputs, same pattern |
| R4 | Clicking Add binds the data to the grid below | written rule | Met | See DEF-02 |
| R5 | Is Supplier / Is Customer choice | image7 | Met | |
| R6 | Select Code / Select Name | image7-8 | Met | Synced both ways |
| R7 | Grid: S.No, Code, Name, Delete | image9 | Met | Adds a Type column |
| R8 | Save and Clear | image7 | Met | |
| R9 | Other type greyed once rows exist | image9 | Deviation | Both types allowed. Project docs record this as confirmed on 2026-12-08 |
| R10 | GST and money `decimal(20,2)` | schema | Met | Exact up to 18 + 2 digits |
| R11 | Lengths: DrawingNo 50, RawMaterial 50, Specification 500, HSN 255 | schema | Met | |
| R12 | Supplier PIN `numeric(6)`, Telephone `numeric(18)`, Mobile `numeric(10)` | schema | Met, with defect | Over-length input is cut (DEF-03) |
| R13 | ItemCode as key, `varchar(255)` | schema | Implementation decision | Numeric ID is the key, code is unique |

Mandatory code and name is an implementation decision. The source allows NULL.

## 5. Test case results

| TC | Area | Test | Result | How |
|---|---|---|---|---|
| 01 | Dashboard | Loads; five counts match the data | PASS | UI |
| 02 | Dashboard | Counts update after create and delete | PASS | UI |
| 03 | Dashboard | Dashboard and navigation links work | PASS | UI |
| 04 | Dashboard | Loading and server-down states | PASS | UI |
| 05 | Dashboard | No script errors in console (only deliberate 4xx) | PASS | UI |
| 06 | Item | Save with mandatory fields only | PASS | UI |
| 07 | Item | Save all fields; values exact, including very large money | PASS | UI |
| 08 | Item | Blank, whitespace and invisible-character code/name rejected | PASS | UI |
| 09 | Item | Duplicate code rejected regardless of case and padding | PASS | UI |
| 10 | Item | Invalid GST and money inputs rejected | PASS | UI |
| 11 | Item | View is read-only; edit changes only what was edited | PASS | UI |
| 12 | Item | Clear reverts; Cancel discards | PASS | UI |
| 13 | Item | Delete removes the item and only its mappings | PASS | UI |
| 14 | Item | Category to sub-category dependency | PASS | UI |
| 15 | Item | Entry date unchanged by edit | PASS | API |
| 16 | Customer | Required, whitespace and email validation | PASS | UI |
| 17 | Customer | All fields persist (trim, Devanagari, multiline) | PASS | UI |
| 18 | Customer | View, edit, duplicate code | PASS | UI |
| 19 | Customer | Country, state, city dependency and clearing | PASS | UI |
| 20 | Customer | Auto-filled Branch shown correctly after changing Login Branch | FAIL (DEF-15) | UI |
| 21 | Customer | Delete unmapped customer | PASS | UI |
| 22 | Customer | Delete of mapped customer blocked | PASS | UI |
| 23 | Supplier | Required and digit-field validation | PASS | UI |
| 24 | Supplier | All fields persist; leading zero kept | PASS | UI |
| 25 | Supplier | Edit and duplicate code | PASS | UI |
| 26 | Supplier | Over-length mobile is rejected, not altered | FAIL (DEF-03) | UI |
| 27 | Supplier | Delete unmapped works; mapped blocked | PASS | UI |
| 28 | Mapping | Add disabled until selection; code and name stay in sync | PASS | UI |
| 29 | Mapping | Add puts the row in the grid at once | PASS | UI |
| 30 | Mapping | Several customers and suppliers on one item | PASS | UI |
| 31 | Mapping | Duplicate mapping rejected | PASS | UI, API |
| 32 | Mapping | Remove and re-add; stored only on Save; survives refresh | PASS | UI |
| 33 | Mapping | Cancel leaves stored mappings unchanged | PASS | UI |
| 34 | Mapping | Save item with no mappings | PASS | UI |
| 35 | Mapping | Enter on a mapping dropdown does not save the item | FAIL (DEF-02) | UI |
| 36 | Mapping | Find the items mapped to a customer or supplier | FAIL (DEF-04) | UI |
| 37 | Mapping | Row order stable after reload | FAIL (DEF-10) | UI |
| 38 | Dropdowns | All 20 + buttons: blank and duplicate rejected, Escape closes | PASS | UI |
| 39 | Dropdowns | New values persist for all 13 lookup types | PASS | UI |
| 40 | Dropdowns | Child disabled until parent chosen; parent change clears it | PASS | UI |
| 41 | Dropdowns | Clear messages and focus after inline add | FAIL (DEF-07, 08) | UI |
| 42 | Lists | Search by code/name; `%` and `_` literal; no-match state | PASS | UI |
| 43 | Lists | Pagination, including after deleting the last row of a page | PASS | UI |
| 44 | Lists | Out-of-range page number in URL | FAIL (DEF-09) | UI |
| 45 | Navigation | Unsaved-changes guard on Cancel, sidebar and Back | PASS | UI |
| 46 | Navigation | Browser warning on refresh or close | BLOCKED | UI |
| 47 | Navigation | Rapid repeated navigation | PASS | UI |
| 48 | Forms | Double-click Save creates one record | PASS | UI |
| 49 | Forms | Duplicate-code error marks the field | FAIL (DEF-06) | UI |
| 50 | Forms | Success banner stays accurate after delete | FAIL (DEF-05) | UI |
| 51 | Forms | Failed save keeps typed data | PASS | UI |
| 52 | Forms | Server down shows one clear error | FAIL (DEF-12) | UI |
| 53 | Robustness | HTML and SQL-like input stays plain text | PASS | UI, API |
| 54 | Robustness | Very long value keeps the list usable | FAIL (DEF-13) | UI |
| 55 | Integrity | Concurrent edit does not destroy the other save | FAIL (DEF-01) | UI |
| 56 | Item | Delete confirmation states what will be lost | FAIL (DEF-11) | UI |
| 57 | Errors | Plain message for a bad record URL | FAIL (DEF-14) | UI |
| 58 | API | 200, 201, 400, 404, 405, 409, 415 used sensibly | PASS | API |
| 59 | API | Server rejects blank, negative, GST over 100, 3 decimals, over-length | PASS | API |
| 60 | API | Fractional, unknown and mismatched IDs rejected | PASS | API |
| 61 | API | Failed create or update saves nothing | PASS | API |
| 62 | API | Update without mapping lists keeps mappings | PASS | API |
| 63 | API | Page size capped at 100; negative page handled | PASS | API |
| 64 | API | Error bodies carry no stack traces | PASS | API |
| 65 | API | Swagger UI loads | PASS | UI |
| 66 | Security | No secrets in tracked files | PASS | Code |
| 67 | Security | No secrets in git history | BLOCKED | |
| 68 | Layout | 1440×900 | PASS | UI |
| 69 | Layout | 1366×768, Save always visible | PASS | UI |
| 70 | Layout | 1024×600, no page-level horizontal scroll | PASS | UI |
| 71 | Accessibility | Tab order on item form, visible focus | PASS | UI |
| 72 | Performance | Large data volume | UNTESTED | |
| 73 | Compatibility | Chrome, Safari, Firefox | UNTESTED | |
| 74 | Quality | Automated tests, build, lint | UNTESTED | |
| 75 | Setup | Clean install from README | UNTESTED | |
| 76 | Resilience | Backend or MySQL restart | UNTESTED | |
| 77 | Accessibility | Screen reader | UNTESTED | |
| 78 | Security | Access from another device on the network | UNTESTED | |

TC-46: the form registers the warning, but this browser cannot show the native prompt. Check it once in Chrome.

## 6. Result counts

| Passed | Failed | Blocked | Untested | Total |
|---|---|---|---|---|
| 55 | 14 | 2 | 7 | 78 |

## 7. Defect register

### DEF-01 · P1 · Item / data integrity: second save silently deletes another user's mapping
- **Steps:** Open the same item for edit in two tabs. Tab A adds a supplier and saves. Tab B changes Material and saves.
- **Expected:** Tab B is told the record changed. The new mapping survives.
- **Actual:** Tab B shows "saved". The supplier mapping is gone.
- **Evidence:** Stored suppliers after A: `["ZZUAT-SUPP-02"]`. After B: `[]`. The backend has no `@Version` field.
- **Impact:** Supplier and customer links disappear with no trace.
- **Correction:** Version check on update, answering 409 "record changed, reload". Needs a new migration, so decide it with your mentor.
- **Severity note:** It is data loss, rated P1 because it needs two editors of one item. Treat it as P0 once two people use the system. The README says "last save wins" but not that mappings are removed.

### DEF-02 · P2 · Mapping: Enter on a mapping dropdown saves the item without the mapping
- **Steps:** New item, enter code and name, pick a supplier in Select Code, press Enter.
- **Expected:** The row is added, or nothing happens.
- **Actual:** The item is saved with no mapping and shows "Item ... saved." A partner selected but not added is also dropped without warning on Save.
- **Evidence:** `uat-screenshots/def02-before-enter.jpg`, `def02-after-enter.jpg`. The mapping dropdowns sit inside the item form, and Save is its submit button.
- **Impact:** The user believes the supplier is linked.
- **Correction:** Make Enter in the mapping area run Add. Warn on Save if a partner is selected but not added.

### DEF-03 · P2 · Supplier: over-length mobile number is cut silently
- **Steps:** Supplier form, type `919876543210` in Mobile, Save.
- **Expected:** Rejected with a message.
- **Actual:** `9198765432` is saved and reported as success.
- **Evidence:** `uat-screenshots/def03-mobile-cut.jpg`.
- **Impact:** A different, valid-looking phone number is stored.
- **Correction:** Let the extra digits be typed and show "at most 10 digits". PIN and Telephone use the same limit mechanism; check them too. The README lists the cut-off as known.

### DEF-04 · P2 · Mapping: no way to see which items a customer or supplier is mapped to
- **Steps:** Try to delete a mapped customer or supplier.
- **Expected:** The items are named, or can be looked up.
- **Actual:** "Customer is mapped to N item(s). Remove the mappings first." No screen lists them.
- **Evidence:** Dashboard mapping cards open the item list, which shows no mappings.
- **Impact:** The user must open items one by one.
- **Correction:** Name the item codes in the message, or list "Mapped items" on the partner view.

### P3 defects

All were observed on screen.

| ID | Module: title | Steps | Expected / actual | Impact | Correction |
|---|---|---|---|---|---|
| DEF-05 | Lists: stale "saved" banner | Save a record, delete it | Expected "deleted". Actual: still says it was saved | Confusing | Replace banner on delete |
| DEF-06 | Forms: duplicate code not marked | Save an existing code | Expected field highlight. Actual: top banner only | Slower correction | Mark and focus the field |
| DEF-07 | Dropdowns: internal names in messages | Add an existing customer type | Expected field label. Actual: "already exists in customer-types" | Looks unfinished | Use the label |
| DEF-08 | Dropdowns: focus and length on inline add | Add a value; type a very long one | Expected focus stays and input is limited. Actual: focus lost; error only after submit | Keyboard users restart | Refocus dropdown; show the limit |
| DEF-09 | Lists: bad page number | Open `/items?page=99` | Expected a valid page. Actual: "No records yet", "Page 100 of 1" | Looks like data is gone | Clamp the page |
| DEF-10 | Mapping: row order changes | Add supplier and customer, save, reopen | Expected same order. Actual: order differs | S.No is unreliable | One ordering rule |
| DEF-11 | Item: delete dialog hides mapping loss | Delete a mapped item | Expected a mention of mappings. Actual: "Delete item X? This cannot be undone." (`def11-delete-dialog.jpg`) | Links lost unknowingly | Show the mapping count |
| DEF-12 | Forms: repeated error | Open item form with server unreachable | Expected one message. Actual: the same message 7 times | Noise | One banner |
| DEF-13 | Lists: long value breaks table | Save a 255-character name with no spaces | Expected wrapping. Actual: actions pushed off screen (`def13-long-value.jpg`) | Needs sideways scrolling | Wrap or truncate cells |
| DEF-14 | Messages: technical or wrong wording | Open `/items/abc`; enter a negative amount | Actual: "Failed to convert 'id' with value: 'abc'"; "positive number" although 0 is allowed | Confusing | Plain wording |
| DEF-15 | Customer/Supplier: Branch shows old value | Change Login Branch on a record with auto-filled Branch | Expected field updates. Actual: changes only on Save | User sees one value, another is stored | Update on selection |

### Enhancements (not defects, not required)
Search by drawing number and HSN; sortable columns; "Save & New"; keep item codes on one line at 1024 px.

## 8. UI/UX evaluation

**Good**
- The three masters behave the same way.
- Save, Cancel and Clear stay visible at all three screen sizes.
- Unsaved changes are guarded. The delete dialog focuses Cancel.
- Clear loading, empty and error states. Logical tab order.

**Weak**
- The item form is 2.1 screens tall at 1366×768 and 3.0 at 1024×600, with mapping at the bottom.
- At 1024 px, item codes wrap onto three lines and few rows fit.
- View mode uses disabled inputs, which are faint.

## 9. Data integrity assessment

**Held:** unique codes and mapping pairs (database constraints); unknown and mismatched references rejected; failed saves leave nothing partial; mapped partners cannot be deleted; item delete removes only its own mappings; large money values exact; client-supplied ID ignored on update.

**Weak:** no concurrent-edit protection (DEF-01); silent cut-off (DEF-03).

**Documented in README, not verified here:** direct SQL does not block blank names or mismatched parent and child; the API accepts free-text city, state and country without an ID.

**Security**
- No login. Outside agreed MVP scope, but a hard production blocker.
- `server.address` is not set, so by Spring default the API listens on all network interfaces. With no login, others on the same Wi-Fi may be able to read or delete data. Inferred from config, not tested.
- No secrets found in tracked files. Git history not scanned.

## 10. ERP readiness scorecard

| Area | /10 | Why |
|---|---|---|
| Functional completeness | 8 | All modules work. No partner-side mapping view, no dropdown value editing |
| Original requirement compliance | 9 | All columns and the written rule; one deliberate deviation |
| Data integrity | 7 | Constraints and atomic saves; no concurrency control, silent cut-off |
| Validation quality | 8 | UI and server agree; digit fields truncate |
| Mapping functionality | 7 | Core works; Enter trap; no reverse view |
| Dropdown management | 7 | Adding works; a mistyped value needs SQL to remove |
| UI design | 8 | Consistent and holds at three sizes |
| User experience | 7 | Good guards; Enter trap, long item form |
| Performance | Unverified | Tested with fewer than 15 records |
| Maintainability | 7 | Small layered code, Flyway; tests exist but were not run; no frontend unit tests |
| Demonstration readiness | 8 | Works end to end once section 13 conditions are met |
| Production readiness | 3 | No login, no concurrency control, development-server setup |

## 11. Open business requirement questions

1. May an item be saved with no mapping?
2. Which fields are mandatory beyond code and name?
3. Customer PIN and phone are free text, supplier ones digits only (as in the source types). Intended?
4. Are GSTIN, HSN and PIN format checks required?
5. Must dropdown values be renamed, deleted or deactivated?
6. Will more than one person edit at a time? This decides the priority of DEF-01 and login.
7. Is a "which items does this supplier supply" view or report needed?

## 12. Recommended corrections

| When | Action |
|---|---|
| Before demo | Appendix A cleanup; free disk space; DEF-02 |
| Before acceptance sign-off | DEF-03, DEF-04, DEF-11 |
| Before more than one user | DEF-01, login, restrict the API's network binding |
| When convenient | Remaining P3. `docs/HANDOVER.md` names `07fa780` as final code, but HEAD is `a73b2a5` |

## 13. Demonstration readiness verdict

**READY WITH CONDITIONS.**

- Run the cleanup SQL and free disk space.
- Click **Add** for mappings. Never press Enter there.
- Demo data is thin: the User dropdown is empty after cleanup, "Demo Silver" sits beside "Silver", and demo items have no sub-category.

## 14. Production readiness verdict

**NOT READY.** No login, no concurrent-edit protection, `/api` forwarding exists only in the Vite development server, and deployment, backup, restart and load behaviour are untested.

## 15. Final acceptance recommendation

**CONDITIONALLY ACCEPTED.**

Conditions: fix DEF-02 and DEF-03; decide DEF-01 before any multi-user use. After that it can be re-assessed as "accepted with minor issues".

## Appendix A: test data and cleanup

All temporary items, customers, suppliers and mappings are deleted. The app has no way to delete dropdown values, so 13 remain. Run this yourself (it has not been run). Use your `DB_NAME` if it differs.

```bash
mysql -u root -p industrial_erp
```

```sql
START TRANSACTION;
DELETE FROM city          WHERE name = 'ZZUAT City';
DELETE FROM state         WHERE name = 'ZZUAT State';
DELETE FROM country       WHERE name = 'ZZUAT Country';
DELETE FROM sub_category  WHERE name = 'ZZUAT SubCategory';
DELETE FROM category      WHERE name = 'ZZUAT Category';
DELETE FROM branch        WHERE name = 'ZZUAT Branch';
DELETE FROM app_user      WHERE username = 'zzuat.operator';
DELETE FROM manufacturer  WHERE name = 'ZZUAT Manufacturer';
DELETE FROM colour        WHERE name = 'ZZUAT Colour';
DELETE FROM unit          WHERE name = 'ZZUAT Unit';
DELETE FROM customer_type WHERE name = 'ZZUAT CustType';
DELETE FROM supplier_type WHERE name = 'ZZUAT SuppType';
DELETE FROM consignee     WHERE name = 'ZZUAT Consignee';
COMMIT;
```

## Appendix B: evidence

`docs/uat-screenshots/`: `def02-*`, `def03-*`, `def11-*`, `def13-*`, and `pass-mapping-1024x600.jpg`, `pass-unsaved-guard.jpg`, `pass-dashboard-after-cleanup.jpg`.
