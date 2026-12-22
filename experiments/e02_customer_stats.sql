-- Experiment 2: per-customer summary table for Q10 (denormalization).
-- In a real system the application (or a trigger) updates this row whenever an order is placed.

DROP TABLE IF EXISTS customer_stats;
CREATE TABLE customer_stats (
    customer_id    BIGINT UNSIGNED PRIMARY KEY,
    order_count    INT      NOT NULL,
    last_order_at  DATETIME NULL,
    KEY idx_customer_stats_count (order_count)
) ENGINE=InnoDB;

INSERT INTO customer_stats
SELECT c.id, COUNT(o.id), MAX(o.order_date)
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.id
GROUP BY c.id;
ANALYZE TABLE customer_stats;
