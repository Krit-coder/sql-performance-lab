-- Same query with YEAR(order_date): the function also blocks partition pruning (all 4 partitions)
SELECT DATE_FORMAT(order_date, '%Y-%m') AS month, SUM(total_amount) AS revenue
FROM orders_partitioned
WHERE YEAR(order_date) = 2025 AND status = 'DELIVERED'
GROUP BY month
ORDER BY month;
