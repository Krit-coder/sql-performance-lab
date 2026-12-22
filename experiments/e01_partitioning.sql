-- Experiment 1: range partitioning by year, compared with the indexed orders table for Q2.
-- MySQL requires the partition column in every unique key, so the PK becomes (id, order_date).
-- orders itself is not changed; this is a copy.

DROP TABLE IF EXISTS orders_partitioned;
CREATE TABLE orders_partitioned (
    id              BIGINT UNSIGNED NOT NULL,
    customer_id     BIGINT UNSIGNED NOT NULL,
    order_date      DATETIME        NOT NULL,
    status          VARCHAR(20)     NOT NULL,
    payment_method  VARCHAR(20)     NOT NULL,
    shipping_city   VARCHAR(50)     NOT NULL,
    shipping_state  VARCHAR(50)     NOT NULL,
    total_amount    DECIMAL(12,2)   NOT NULL,
    updated_at      DATETIME        NOT NULL,
    PRIMARY KEY (id, order_date)
) ENGINE=InnoDB
PARTITION BY RANGE COLUMNS (order_date) (
    PARTITION p2024 VALUES LESS THAN ('2025-01-01'),
    PARTITION p2025 VALUES LESS THAN ('2026-01-01'),
    PARTITION p2026 VALUES LESS THAN ('2027-01-01'),
    PARTITION pmax  VALUES LESS THAN (MAXVALUE)
);

INSERT INTO orders_partitioned SELECT * FROM orders;
ANALYZE TABLE orders_partitioned;
