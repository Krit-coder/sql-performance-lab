-- Q5: overdue invoices, oldest first
-- Problem : full scan of 2.4M invoices + filesort to return 50 rows (348 ms)
-- Fix     : composite index - equality (status) first, then the sort column (due_date)

CREATE INDEX idx_invoices_status_due ON invoices (status, due_date);