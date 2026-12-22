SELECT id, invoice_no, amount, due_date
FROM invoices
WHERE status = 'OVERDUE'
ORDER BY due_date
    LIMIT 50;