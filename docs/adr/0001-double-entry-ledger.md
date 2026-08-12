# ADR 0001: Double-entry ledger invariant

- Status: accepted
- Date: 2026-08-11

Every transfer produces a debit and credit whose sum is zero. Application code
checks the invariant before persistence, while a deferred PostgreSQL constraint
trigger checks it again at transaction commit. Accounts are locked in UUID order
to avoid deadlocks between opposing concurrent transfers.
