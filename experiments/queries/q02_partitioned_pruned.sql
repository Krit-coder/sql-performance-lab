-- Q2 on the partitioned copy with a date range: only partition p2025 is scanned (pruning)
SELECT DATE_FORMAT(order_date, '%Y-%m') AS month, SUM(total_amount) AS revenue
FROM orders_partitioned
WHERE status = 'DELIVERED'
  AND order_date >= '2025-01-01' AND order_date < '2026-01-01'
GROUP BY month
ORDER BY month;
