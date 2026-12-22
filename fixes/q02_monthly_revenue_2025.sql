-- Q2: monthly revenue 2025
-- Problem : full scan; YEAR(order_date) prevents a range seek
-- Fix     : covering index (status, order_date, total_amount) + rewrite YEAR() as a date range

CREATE INDEX idx_orders_status_date_amount ON orders (status, order_date, total_amount);