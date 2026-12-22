SELECT DATE_FORMAT(order_date, '%Y-%m') AS month, SUM(total_amount) AS revenue
FROM orders
WHERE YEAR(order_date) = 2025 AND status = 'DELIVERED'
GROUP BY month
ORDER BY month;