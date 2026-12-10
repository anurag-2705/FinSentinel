-- Prevent duplicate debit or credit entries
-- for the same financial transaction.

ALTER TABLE ledger_entries
ADD CONSTRAINT uq_ledger_transaction_entry_type
UNIQUE (transaction_id, entry_type);