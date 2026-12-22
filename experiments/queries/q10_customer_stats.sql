-- Q10 using the maintained summary table: index ref on order_count = 0
SELECT c.id, c.email
FROM customer_stats s
JOIN customers c ON c.id = s.customer_id
WHERE s.order_count = 0;
