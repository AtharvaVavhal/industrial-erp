# Handover report (2026-12-08)

Application code is final at commit `07fa780`; later commits change only documentation and screenshots.
The project is **feature-frozen**. Nothing has been deployed or pushed; the repository has no remote.

## Checklist

| # | Item | Status | Evidence |
|---|---|---|---|
| 1 | Clean working tree | Done | Clean at `07fa780` before the handover documents were added |
| 2 | Latest commit | Done | `07fa780` plus the documentation commit containing this file |
| 3 | Screenshots of major pages | Done | 16 files in `docs/screenshots/`, demo data, 1440 px wide |
| 4 | Installation and startup instructions | Done | `README.md` |
| 5 | Prerequisites | Done | JDK 17, Node.js 20.19+ or 22.12+, MySQL 8.0.19+ (`README.md`) |
| 6 | Migrations and demo data | Verified | Fresh clone on an empty throwaway MySQL 9.6 server (see below) |
| 7 | No tracked secrets | Verified | Only `.env.example` files tracked; the local database password is in no file or commit |
| 8 | 5-minute walkthrough | Verified | `README.md`; every step rehearsed in a browser (not timed with a presenter) |
| 9 | Open questions and limitations | Done | Below and in `README.md` |
| 10 | Frontend and backend running | Confirmed at handover | <http://localhost:5173>, <http://localhost:8080/swagger-ui.html> |

## Verification

| Check | Result |
|---|---|
| Backend tests | 13/13, on the project database and on an empty one |
| API smoke test | 61/61 |
| Browser end-to-end | 27/27, no console errors |
| Frontend install, build, lint | Pass from a fresh clone; npm reported 0 vulnerabilities |
| Migrations V1-V4 | Applied to an empty database: 36 states, 10 units, no masters |
| Demo data | Load: 3 items, 2 customers, 2 suppliers, 6 mappings. Loading twice adds nothing. Remove leaves none |

Not verified: `scripts/setup-db.sh` was not re-run (it would reset the local database password; its SQL
was run by hand on the throwaway server). Maven and npm used local caches. MySQL 8.0, newer JDKs,
Windows and Linux are untested.

## Compliance

80 source fields: **69 PASS, 11 need mentor confirmation, 0 fail, 0 mismatch**
(`VALIDATION_AUDIT.md`). Full compliance is not claimed while the questions below are open.

## Questions for the mentor

1. Should Item Name and the customer and supplier code and name stay mandatory? The source allows NULL.
2. Must an item have at least one customer or supplier mapping before it can be saved?
3. Should PIN, telephone and mobile follow one format for customers and suppliers?
4. Are format checks wanted for GSTIN, HSN, PIN and mobile?

## Known limitations

See "Known limitations" in `README.md`. The main ones: no login or permissions, last save wins,
dropdown values cannot be renamed or deleted, little format checking, and a development-server setup
only (no production deployment).

## Before the demonstration

- Start each server in its own terminal (`README.md`, "Start").
- Check the demo data is present: `./scripts/demo-data.sh load` is safe to repeat.
- Rehearse the walkthrough once and delete the three records it creates.

## Passing the project on

Do not copy or zip the folder as it is: it contains `backend/.env` with the local database password.
Export only tracked files:

```bash
git archive --format=zip -o ../industrial-erp.zip HEAD
```

The recipient creates their own `backend/.env` with `scripts/setup-db.sh`.
