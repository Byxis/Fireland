ALTER TABLE economy_invoices ADD COLUMN IF NOT EXISTS state VARCHAR(20) DEFAULT 'CONFIRMED' NOT NULL;

CREATE INDEX IF NOT EXISTS by_invoice_state ON economy_invoices (state);
