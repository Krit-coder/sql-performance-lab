-- Final index set: every fix applied. The base schema keeps only PKs + business unique keys.
-- 4 indexes serve all 10 queries.

CREATE INDEX idx_orders_customer_date          ON orders (customer_id, order_date);               -- Q1, Q10
CREATE INDEX idx_orders_status_date_id_amount  ON orders (status, order_date, id, total_amount);  -- Q2, Q3, Q6, Q9
CREATE INDEX idx_invoices_status_due           ON invoices (status, due_date);                    -- Q5
CREATE INDEX idx_order_items_order_product_qty ON order_items (order_id, product_id, quantity);   -- Q6, Q7