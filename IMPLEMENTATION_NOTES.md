# UC01–UC21 implementation notes

## Deployment

Existing installations must apply `database/migrations/001-housing-history.sql`
before deploying the housing API. It creates two tables and backfills membership
history without deleting/repricing existing records. New installations use the
updated schema.sql and seed_data.sql. Do not reset the MySQL volume.

## Policies

- Account creation requires an authenticated ADMIN. The provided requirements
  describe board accounts but do not authorize public administrator signup.
- Password change revokes the current JWT using invalidated_tokens in the same
  transaction as the password update. Other sessions are not revoked.
- Housing and fee APIs require ADMIN. Payment creator comes from authenticated
  username, not a client-supplied user ID. Administrators manage all households;
  this is not a resident self-payment API.
- Vehicle debts use one common fee_types.unit_price per ACTIVE vehicle. They
  do not infer vehicle-type tariffs from historical seed payments. Existing
  debts and payments remain unchanged.
- Mandatory unsupported units and voluntary commitment-based campaigns return
  business errors instead of silently omitting debt generation.
- Campaign fee type cannot change. Once debts exist, billing month/year cannot
  change either. Only name/due date may be edited while OPEN. Closing disallows
  further payments. No debt adjustment/repricing workflow is provided.
- Payment reads lock debt rows inside a transaction; overpayment and closed/paid
  debts are rejected.

## Known incomplete areas

This change is not a full implementation of every requested UC06–UC11 behavior.
Population changes currently support transfers only. Resident/household/member
physical deletion is intentionally rejected to preserve history. Membership
update/end-date workflows, historical correction/audit, and full CRUD integration
tests remain incomplete. Current resident relation edits update active membership
and do not create separate relation-change history. Housing forms use numeric
foreign-key IDs rather than lookup selectors. Temporary records are validated
and searchable but do not automatically schedule current resident status changes.
The migration has not been applied to the running database by this task.

Frontend tests use Node's built-in runner (no additional libraries). They cover
search filtering, date normalization, household grouping, and payer payloads.
Backend tests use the existing JUnit/Mockito, JDBC, and Apache POI dependencies;
the context test connects to existing MySQL.

## Household heads and actual fee payers

- The members page groups by household ID (not names), keeps empty households
  visible, and expands one household at a time with the head listed first.
- Reassignment selects an existing resident in the same ACTIVE household. The
  household name, resident roles, and current membership roles update together;
  the previous head becomes `Khác`. Ended memberships are not overwritten.
- Board administrators can record a household payment from any of its residents
  through `payerResidentId`, or explicitly enter another actual payer's name.
  Selected resident names are resolved on the server, not trusted from the UI.
  Manual payer entry starts empty rather than silently assuming the head paid.
- Payments are credited to the existing household debt. `payments.payer_name`
  stores the payer's name at payment time; subsequent resident renames, transfers,
  and head changes do not update this snapshot. No payer backfill or database
  migration is introduced by this feature. Missing historical payer names display
  `Chưa ghi nhận`, never an inferred current household head.
- Payment history and Excel use the same filters, including payer-name search.
  On-screen history is capped at 1,000 transactions; aggregate totals and exports
  are not capped. The history export is an XLSX file, and report exports preserve
  `Khoan thu` while adding `Giao dich`, with separate head/payer columns and
  numeric payment amounts and totals.

### Regression checks

Run `npm.cmd test`, `npm.cmd run lint`, and `npm.cmd run build` in the frontend.
Run `mvnw.cmd clean test` in the backend for a clean build. A clean build also
avoids stale IDE-generated classes when Maven and VS Code share `target`.

`HouseholdPaymentDatabaseTest` is opt-in and uses the existing migrated MySQL
schema, with all fixtures and changes rolled back. To enable it in PowerShell:

```powershell
$env:BLUEMOON_DB_TESTS = 'true'
$env:BLUEMOON_TEST_DB_PASSWORD = $env:SPRING_DATASOURCE_PASSWORD
.\mvnw.cmd '-Dspring.sql.init.mode=never' verify
```

Supply `BLUEMOON_TEST_DB_PASSWORD` with the local MySQL password if
`SPRING_DATASOURCE_PASSWORD` is not set. Optional `BLUEMOON_TEST_DB_URL` and
`BLUEMOON_TEST_DB_USER` override localhost/bluemoon defaults. Disabling SQL init
for verification prevents the unrelated existing seed-repair script from running.
Rolled-back test inserts may still advance MySQL AUTO_INCREMENT sequences.

Validation on 2026-12-12: 21 frontend tests and 46 backend tests passed, including
four MySQL regression tests and the application-context test; the frontend build
and Maven package verification succeeded. Frontend lint had 0 errors and 12
warnings (React effect/dependency and context-export warnings).

Read-only headless Chrome checks against the packaged backend and production
frontend also passed: household expansion/collapse, head-first member ordering,
same-household reassignment choices, member/head payer selection, blank required
manual payer entry, history payer filtering, and both live Excel downloads. No
uncaught browser JavaScript exceptions were reported. Actual payment and head
updates were exercised in the rolled-back MySQL tests rather than submitted
against existing sample households. The original 15 payments, one building, and
one user remained after verification.