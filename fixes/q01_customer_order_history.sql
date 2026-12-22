-- Q1: customer order history
-- Problem : full scan of 3M rows + filesort to return 27 rows (378 ms)
-- Fix     : composite index - equality column first, then the sort column

CREATE INDEX idx_orders_customer_date ON orders (customer_id, order_date);