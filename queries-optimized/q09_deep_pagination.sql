-- Keyset pagination: the values are the last row of the previous page
-- (row 1,000,000 in "status = DELIVERED ORDER BY order_date DESC, id DESC").
SELECT id, customer_id, order_date, total_amount
FROM orders
WHERE status = 'DELIVERED'
  AND (order_date < '2025-12-10 22:32:05'
       OR (order_date = '2025-12-10 22:32:05' AND id < 1356767))
ORDER BY order_date DESC, id DESC
LIMIT 20;
