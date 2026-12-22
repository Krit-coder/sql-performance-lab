-- The original Q10, re-measured with the Q1 index in place (plan changes to nested-loop antijoin)
SELECT c.id, c.email
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.id
WHERE o.id IS NULL;
