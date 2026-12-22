-- Q6: top 10 bestsellers, last 90 days
-- Problem : join orders -> order_items with no index on order_items.order_id;
--           full scan of order_items (8.4M) + 8.4M PK lookups into orders (6,451 ms)
-- Fix     : covering index on the join column + the columns the query reads

CREATE INDEX idx_order_items_order_product_qty ON order_items (order_id, product_id, quantity);