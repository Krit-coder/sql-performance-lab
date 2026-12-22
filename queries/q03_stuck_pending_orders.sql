SELECT id, customer_id, order_date, total_amount
FROM orders
WHERE status = 'PENDING' AND order_date < '2026-12-18'
ORDER BY order_date
    LIMIT 100;