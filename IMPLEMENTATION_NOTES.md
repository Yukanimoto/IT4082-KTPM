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
search filtering, not rendered UI/API interactions. Backend service tests use the
existing JUnit/Mockito dependencies; the context test connects to existing MySQL.