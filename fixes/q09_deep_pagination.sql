-- Q9: admin order list, page 50,001 (OFFSET 1,000,000)
-- Problem : OFFSET makes MySQL produce and throw away 1,000,000 rows before returning 20 (1,237 ms).
--           After the Q2 index existed, the optimizer even switched to walking that index backwards
--           with 1M row lookups, which is slower than the original full scan.
-- Fix     : keyset (seek) pagination - remember the last row of the previous page (order_date, id)
--           and ask for rows strictly before it. Needs a unique, index-ordered sort key, so ORDER BY
--           order_date DESC, id DESC (id breaks ties between orders placed in the same second).
--
-- Index   : the Q2 index (status, order_date, total_amount) can't serve "order_date, id" order:
--           inside one order_date its entries are ordered by total_amount, then id.
--           Replace it with (status, order_date, id, total_amount):
--             - keyset order (status, order_date, id) is now the index order
--             - still covering for Q2 (total_amount) and Q6 (id = join key)
--             - still serves Q3 (status, order_date prefix)
--           Same size as before: InnoDB already appends the PK (id) to every secondary index,
--           so listing id explicitly only moves it ahead of total_amount.
--           Create the new index first, then drop the old one, so there is no window without one.

CREATE INDEX idx_orders_status_date_id_amount ON orders (status, order_date, id, total_amount);
DROP INDEX idx_orders_status_date_amount ON orders;
