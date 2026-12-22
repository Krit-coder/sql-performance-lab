# Applies the Q7-Q10 fixes, re-measures the queries affected by the index change,
# and runs the extra experiments (partitioning, summary table, index sizes, insert cost).
# Run from the project root:
#   powershell -ExecutionPolicy Bypass -File benchmarks/run-q07-q10.ps1
# Takes about 3-5 minutes (copying 3M orders into the partitioned table is the slow part).

$running = docker inspect -f '{{.State.Running}}' perf-lab-mysql 2>$null
if ($running -ne 'true') {
    Write-Host "perf-lab-mysql is not running. Start it with: docker compose up -d --wait" -ForegroundColor Red
    exit 1
}

function Invoke-Lab([string]$sql) {
    docker exec -e MYSQL_PWD=lab perf-lab-mysql mysql -ulab perf_lab -N -s -e $sql
}
function Invoke-LabFile([string]$path) {
    Get-Content $path | docker exec -i -e MYSQL_PWD=lab perf-lab-mysql mysql -ulab perf_lab
}
function Step([string]$text) { Write-Host "`n=== $text" -ForegroundColor Cyan }

# 1. Index change for Q9 (replaces the Q2 index with one that also serves keyset pagination)
Step "Q9 index change"
$hasNew = Invoke-Lab "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='perf_lab' AND TABLE_NAME='orders' AND INDEX_NAME='idx_orders_status_date_id_amount'"
if ($hasNew -eq '0') {
    Invoke-LabFile "fixes/q09_deep_pagination.sql"
    Write-Host "created idx_orders_status_date_id_amount, dropped idx_orders_status_date_amount"
} else {
    Write-Host "already applied - skipping"
}

# 2. Optimized measurements: Q7-Q10, plus Q2/Q3/Q6 again because their index changed
Step "Optimized measurements"
$bench = "benchmarks/explain.ps1"
& $bench -Phase optimized -Only q07
& $bench -Phase optimized -Only q08 -QueryDir queries-optimized
& $bench -Phase optimized -Only q09 -QueryDir queries-optimized
& $bench -Phase optimized -Only q10 -QueryDir queries-optimized
& $bench -Phase optimized -Only q02 -QueryDir queries-optimized
& $bench -Phase optimized -Only q03
& $bench -Phase optimized -Only q06 -QueryDir queries-optimized

# 3. Experiments
Step "Experiment 1: partitioned copy of orders (about 1-2 min)"
Invoke-LabFile "experiments/e01_partitioning.sql" | Out-Null
Step "Experiment 2: customer_stats summary table"
Invoke-LabFile "experiments/e02_customer_stats.sql" | Out-Null
Step "Experiment queries"
& $bench -Phase experiments -QueryDir experiments/queries

# 4. Index sizes (needs root for mysql.innodb_index_stats)
Step "Index sizes -> benchmarks/index_sizes.txt"
docker exec -e MYSQL_PWD=root perf-lab-mysql mysql -uroot -t -e "SELECT table_name, index_name, ROUND(stat_value * @@innodb_page_size / 1048576, 1) AS size_mb FROM mysql.innodb_index_stats WHERE database_name = 'perf_lab' AND stat_name = 'size' AND table_name IN ('customers','products','orders','order_items','invoices') ORDER BY table_name, index_name;" |
    Tee-Object -FilePath "benchmarks/index_sizes.txt"

# 5. Insert cost: 500K orders into a copy with no secondary indexes vs. a copy with the final indexes
Step "Insert cost -> benchmarks/insert_cost.txt"
Invoke-Lab "DROP TABLE IF EXISTS ins_noidx, ins_idx; CREATE TABLE ins_noidx LIKE orders; ALTER TABLE ins_noidx DROP INDEX idx_orders_customer_date, DROP INDEX idx_orders_status_date_id_amount; CREATE TABLE ins_idx LIKE orders;"
$lines = @("Insert 500,000 orders (INSERT ... SELECT), seconds", "table      run  seconds")
foreach ($run in 1..2) {
    foreach ($t in @('ins_noidx', 'ins_idx')) {
        Invoke-Lab "TRUNCATE TABLE $t"
        $secs = (Measure-Command { Invoke-Lab "INSERT INTO $t SELECT * FROM orders WHERE id <= 500000" }).TotalSeconds
        $lines += ("{0,-10} {1,3}  {2,7:N2}" -f $t, $run, $secs)
    }
}
Invoke-Lab "DROP TABLE ins_noidx, ins_idx"
$lines | Tee-Object -FilePath "benchmarks/insert_cost.txt"

Step "Done. Results: benchmarks/optimized, benchmarks/experiments, index_sizes.txt, insert_cost.txt"
