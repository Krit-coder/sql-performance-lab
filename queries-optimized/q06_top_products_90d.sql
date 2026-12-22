SELECT oi.product_id, SUM(oi.quantity) AS units_sold
FROM orders o
         JOIN order_items oi ON oi.order_id = o.id
WHERE o.status IN ('PENDING', 'SHIPPED', 'DELIVERED')
  AND o.order_date >= '2026-09-21' AND o.order_date < '2026-12-21'
GROUP BY oi.product_id
ORDER BY units_sold DESC
    LIMIT 10;