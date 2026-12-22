SELECT id, order_date, status, total_amount
FROM orders
WHERE customer_id = 12345
ORDER BY order_date DESC
    LIMIT 20;