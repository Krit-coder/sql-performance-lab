param([string]$Phase = "baseline", [int]$Runs = 3, [string]$QueryDir = "queries", [string]$Only = "q")
$running = docker inspect -f '{{.State.Running}}' perf-lab-mysql 2>$null
if ($running -ne 'true') {
    Write-Host "perf-lab-mysql is not running. Start it with: docker compose up -d --wait" -ForegroundColor Red
    exit 1
}
$outDir = "benchmarks/$Phase"
New-Item -ItemType Directory -Force $outDir | Out-Null
$summary = @()

function Invoke-Sql([string]$sql, [string[]]$flags) {
    # MYSQL_PWD avoids the "password on command line" warning in the output
    docker exec -e MYSQL_PWD=lab perf-lab-mysql mysql -ulab perf_lab @flags -e $sql
}

foreach ($file in Get-ChildItem $QueryDir -Filter "$Only*.sql" | Sort-Object Name) {
    # Strip comments, collapse to one line, drop trailing semicolon
    $sql = ((Get-Content $file.FullName -Raw) -replace '--.*', '' -replace '\s+', ' ').Trim().TrimEnd(';')
    $out = Join-Path $outDir "$($file.BaseName).txt"

    @("== $($file.Name) ==", $sql, "", "--- EXPLAIN ---") | Set-Content $out
    Invoke-Sql "EXPLAIN $sql" @('-t') | Add-Content $out

    $times = @()
    for ($i = 1; $i -le $Runs; $i++) {
        $plan = @(Invoke-Sql "EXPLAIN ANALYZE $sql" @('-N', '-s', '--raw'))
        @("", "--- EXPLAIN ANALYZE run $i ---") + $plan | Add-Content $out
                if ($plan[0] -match 'actual time=\S+?\.\.([\d.]+(?:e[-+]?\d+)?)') { $times += [double]$Matches[1] }
    }
        if ($times.Count -eq 0) {
            Write-Warning "$($file.BaseName): no timing captured - check $out"
            continue
        }
        $median = ($times | Sort-Object)[[math]::Floor($times.Count / 2)]
    $summary += [pscustomobject]@{ query = $file.BaseName; median_ms = $median; runs_ms = ($times -join ' | ') }
    Write-Host ("{0,-35} {1,12:N3} ms" -f $file.BaseName, $median)
}

$csvPath = Join-Path $outDir "summary.csv"
$kept = @()
if (Test-Path $csvPath) {
    # keep rows for queries not measured in this run
    $kept = @(Import-Csv $csvPath | Where-Object { $summary.query -notcontains $_.query })
}
@($kept) + $summary | Sort-Object query | Export-Csv $csvPath -NoTypeInformation