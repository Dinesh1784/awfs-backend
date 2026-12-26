-- V5: speed up period filters on invoices
CREATE INDEX idx_invoice_paid_on ON invoice (paid_on) WHERE paid;
CREATE INDEX idx_invoice_status_created ON invoice (status, created_at);
