-- Bulk-load settings: skip work that isn't needed for a trusted one-time load
SET SESSION sql_log_bin = 0;       -- don't write 15M rows to the binary log too
SET SESSION unique_checks = 0;     -- defer unique-index checks (data is generated unique)
SET SESSION foreign_key_checks = 0;

LOAD DATA LOCAL INFILE '/data/customers.csv' INTO TABLE customers
  FIELDS TERMINATED BY ',' LINES TERMINATED BY '\n'
  (id, full_name, email, phone, city, state, tier, is_active, created_at);

LOAD DATA LOCAL INFILE '/data/products.csv' INTO TABLE products
  FIELDS TERMINATED BY ',' LINES TERMINATED BY '\n'
  (id, sku, name, category, brand, price, is_active, created_at);

LOAD DATA LOCAL INFILE '/data/orders.csv' INTO TABLE orders
  FIELDS TERMINATED BY ',' LINES TERMINATED BY '\n'
  (id, customer_id, order_date, status, payment_method, shipping_city, shipping_state, total_amount, updated_at);

LOAD DATA LOCAL INFILE '/data/order_items.csv' INTO TABLE order_items
  FIELDS TERMINATED BY ',' LINES TERMINATED BY '\n'
  (id, order_id, product_id, quantity, unit_price, discount);

LOAD DATA LOCAL INFILE '/data/invoices.csv' INTO TABLE invoices
  FIELDS TERMINATED BY ',' LINES TERMINATED BY '\n'
  (id, order_id, invoice_no, invoice_date, due_date, amount, tax_amount, status, paid_at);

SET SESSION unique_checks = 1;
SET SESSION foreign_key_checks = 1;

-- Refresh optimizer statistics so EXPLAIN plans are accurate
ANALYZE TABLE customers, products, orders, order_items, invoices;

SELECT 'customers' AS tbl, COUNT(*) AS row_count FROM customers
UNION ALL SELECT 'products',    COUNT(*) FROM products
UNION ALL SELECT 'orders',      COUNT(*) FROM orders
UNION ALL SELECT 'order_items', COUNT(*) FROM order_items
UNION ALL SELECT 'invoices',    COUNT(*) FROM invoices;