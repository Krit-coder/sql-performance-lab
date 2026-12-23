# SQL Performance Lab

Ten slow queries on a 14.35M-row MySQL e-commerce database, diagnosed with `EXPLAIN ANALYZE` and fixed with indexes and query rewrites, with every result measured. A Spring Boot module shows the JPA N+1 problem and five ways to fix it.

![Before vs after for all 10 queries](benchmarks/results-chart.png)

## Results

Median of 5 `EXPLAIN ANALYZE` runs per query (`benchmarks/final.ps1`). **Before** = primary keys and business unique keys only. **After** = the 4 indexes in [`fixes/final_index_set.sql`](fixes/final_index_set.sql) plus the rewritten queries in [`queries-optimized/`](queries-optimized/).

| # | Query | Problem found in the plan | Fix | Before (ms) | After (ms) | Speed-up |
|---|---|---|---|---:|---:|---:|
| Q1 | Customer order history | Full scan of 3M rows + filesort for 27 matches | Index `(customer_id, order_date)` | 364 | 0.065 | ~5,600x |
| Q2 | Monthly revenue 2025 | `YEAR(order_date)` hides the column from any index | Covering index + rewrite as a date range | 689 | 387 | 1.8x |
| Q3 | Stuck PENDING orders | Full scan + filesort | None new: reuses the Q2/Q9 index | 405 | 0.44 | ~930x |
| Q4 | Invoice by number | `varchar_col = 2025000123` forces implicit conversion; unique index ignored | Compare string to string | 347 | const* | >1,000x |
| Q5 | Overdue invoices, oldest first | Full scan + filesort of 2.4M rows | Index `(status, due_date)` | 338 | 1.41 | ~240x |
| Q6 | Top 10 products, last 90 days | Unindexed join column: 8.4M PK lookups; `<>` blocks the second index column | Covering index on `order_items (order_id, ...)` + `<>` rewritten as `IN` | 7,180 | 1,312 | 5.5x |
| Q7 | Order details page | Full scan of 8.4M order items for 3 rows | None new: reuses the Q6 index | 1,480 | 0.024 | ~61,000x |
| Q8 | Login by email | `LOWER(email)` hides the column from the unique index | Drop `LOWER()`: the `_ci` collation already ignores case | 84 | const* | >1,000x |
| Q9 | Admin order list, page 50,001 | `OFFSET 1000000` reads and discards a million rows | Keyset pagination + index `(status, order_date, id, total_amount)` | 1,111 | 0.50 | ~2,200x |
| Q10 | Customers who never ordered | Anti-join must check all 500K customers | No index fix exists; `NOT EXISTS` for clarity | 546 | 627 | none |

\* const lookups (unique index + equality) read the row during optimization, which `EXPLAIN ANALYZE` does not time; the real cost is a single B-tree lookup.

Full plans for every run are in `benchmarks/final-baseline/` and `benchmarks/final-optimized/`.

## What the lab shows

- **Read the plan before adding an index.** Every fix starts from `type`, `key`, `rows` and `Extra` in `EXPLAIN`, and the actual rows and time per step in `EXPLAIN ANALYZE`.
- **Column order in a composite index:** equality columns first, then the range or sort column (Q1, Q5).
- **Functions and type conversion disable indexes:** `YEAR(col)`, `LOWER(col)` and `varchar_col = number` (Q2, Q4, Q8). `EXPLAIN` + `SHOW WARNINGS` names the conversion directly.
- **`<>` is a range, `IN` is equalities:** after a range on the first index column MySQL can't use the next one (Q6).
- **Reuse before creating:** 4 indexes serve all 10 queries; Q3 and Q7 needed none of their own.
- **ORDER BY + LIMIT can beat selectivity:** an index on a 31% column still reads only 50 rows when it also supplies the sort order (Q5).
- **Indexes can make other queries slower:** with the indexes in place, the original `OFFSET` query and Q10 both picked worse plans (see experiments). Re-check plans after every index change.
- **Not everything is an index problem:** Q10 must examine every customer; the fix is a maintained summary table.
- **Reports have a floor:** Q2 and Q6 genuinely aggregate 800K+ rows; the next step would be pre-aggregated summary tables.

## Experiments

| Experiment | Result |
|---|---|
| Q2 on a copy of `orders` partitioned by year (`experiments/e01_partitioning.sql`) | 397 ms with partition pruning and no secondary index, about the same as the covering index (404 ms) |
| Same query using `YEAR(order_date)` | 720 ms: the function blocks partition pruning, the same way it blocks indexes |
| Original Q9 `OFFSET` query with the final indexes | 1,414 ms vs 1,237 ms with none: the optimizer chose a backward index walk with 1M row lookups |
| Q10 via a `customer_stats` summary table (`experiments/e02_customer_stats.sql`) | 86 ms vs ~600 ms, at the cost of one extra write per order |
| Cost of indexes | The 4 indexes add ~570 MB to ~990 MB of table data; inserting 500K orders takes 3.5 s with them vs 1.7 s without (`benchmarks/insert_cost.txt`, `benchmarks/index_sizes.txt`) |

## JPA N+1 (`jpa-n-plus-one/`)

Spring Boot 4.2 (Hibernate 7) loading one "My Orders" page: 20 orders with their items and product names. Statement counts come from Hibernate Statistics in JUnit tests against the same database.

| Approach | SQL queries |
|---|---:|
| Plain lazy loading | 77 |
| `JOIN FETCH` | 1 |
| `@EntityGraph` | 1 |
| Two-step: page of IDs, then fetch join by IDs | 2 |
| Batch fetching (`hibernate.default_batch_fetch_size`) with unchanged code | 3 |
| DTO projection (native SQL) | 1 |

Hibernate 7 pushes `LIMIT` into a derived table when paging over a collection fetch; older versions paginated in memory (warning `HHH90003004`), which is why the two-step pattern exists.

## Dataset

| Table | Rows |
|---|---:|
| customers | 500,000 |
| products | 50,000 |
| orders | 3,000,000 |
| order_items | 8,402,708 |
| invoices | 2,400,038 |

Generated by a seeded Java program (seed 42, so the data is identical on every machine) with realistic skew: 80% of orders from 20% of customers, bestseller products, a festive-season spike, and uneven status values. Loaded with `LOAD DATA LOCAL INFILE` in about 30 seconds.

MySQL 8.4 runs in Docker with a deliberately small 512 MB buffer pool, so the data doesn't fit in memory and slow plans really read from disk.

## Run it yourself

Requirements: Docker Desktop, Java 21, PowerShell (Windows).

```powershell
copy .env.example .env
docker compose up -d --wait                       # MySQL 8.4 on port 3307, schema created automatically
java data-generator/DataGenerator.java            # writes ~850 MB of CSVs to ./data (about 10 s)
Get-Content data-generator/load.sql | docker exec -i perf-lab-mysql mysql -uroot -proot --local-infile=1 perf_lab
powershell -ExecutionPolicy Bypass -File benchmarks/final.ps1   # before/after for all 10 queries, about 6 min
```

For the N+1 demo: `cd jpa-n-plus-one` and `./mvnw test`.

## Repository layout

| Path | Contents |
|---|---|
| `mysql/init/01_schema.sql` | Baseline schema: primary keys and business unique keys only |
| `data-generator/` | Seeded data generator and bulk-load script |
| `queries/` | The 10 original queries |
| `queries-optimized/` | Rewritten versions (Q2, Q4, Q6, Q8, Q9, Q10) |
| `fixes/` | One file per query explaining the problem and fix; `final_index_set.sql` is the end state |
| `experiments/` | Partitioning, summary table, and regression checks |
| `benchmarks/` | Benchmark scripts, raw `EXPLAIN ANALYZE` output for every run, summaries, chart |
| `jpa-n-plus-one/` | Spring Boot N+1 demo with query-counting tests |
