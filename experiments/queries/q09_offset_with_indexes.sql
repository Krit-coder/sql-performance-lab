-- The original OFFSET query, re-measured with the final indexes in place (regression check)
SELECT id, customer_id, order_date, total_amount
FROM orders
WHERE status = 'DELIVERED'
ORDER BY order_date DESC
LIMIT 20 OFFSET 1000000;
