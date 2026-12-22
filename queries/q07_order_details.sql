SELECT oi.id, oi.product_id, p.name, oi.quantity, oi.unit_price, oi.discount
FROM order_items oi
         JOIN products p ON p.id = oi.product_id
WHERE oi.order_id = 1500000;