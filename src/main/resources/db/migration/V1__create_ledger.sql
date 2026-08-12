CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    balance NUMERIC(19, 2) NOT NULL CHECK (balance >= 0),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE transfers (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    source_account_id UUID NOT NULL REFERENCES accounts(id),
    destination_account_id UUID NOT NULL REFERENCES accounts(id),
    amount NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    status VARCHAR(30) NOT NULL,
    risk_reason VARCHAR(120),
    created_at TIMESTAMPTZ NOT NULL,
    CHECK (source_account_id <> destination_account_id)
);

CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    transfer_id UUID NOT NULL REFERENCES transfers(id) ON DELETE RESTRICT,
    account_id UUID NOT NULL REFERENCES accounts(id),
    amount NUMERIC(19, 2) NOT NULL CHECK (amount <> 0),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_ledger_transfer ON ledger_entries(transfer_id);
CREATE INDEX idx_ledger_account ON ledger_entries(account_id, created_at);

CREATE OR REPLACE FUNCTION enforce_balanced_transfer()
RETURNS TRIGGER AS $$
DECLARE
    affected_transfer UUID;
    entry_total NUMERIC(19, 2);
BEGIN
    affected_transfer := COALESCE(NEW.transfer_id, OLD.transfer_id);
    SELECT COALESCE(SUM(amount), 0) INTO entry_total
    FROM ledger_entries WHERE transfer_id = affected_transfer;
    IF entry_total <> 0 THEN
        RAISE EXCEPTION 'unbalanced ledger transfer %, total %', affected_transfer, entry_total;
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER ledger_entries_must_balance
AFTER INSERT OR UPDATE OR DELETE ON ledger_entries
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION enforce_balanced_transfer();

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unpublished ON outbox_events(occurred_at)
WHERE published_at IS NULL;

CREATE TABLE processed_risk_events (
    id UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL
);
