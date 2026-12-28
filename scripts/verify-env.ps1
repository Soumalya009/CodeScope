# CodeScope - read-only environment check. Changes nothing on your machine.
$ErrorActionPreference = 'Continue'
$script:failed = 0

function Get-Text($exe, [string[]]$arguments) {
    if (-not (Get-Command $exe -ErrorAction SilentlyContinue)) { return '' }
    try { return ((& $exe @arguments 2>&1 | ForEach-Object { "$_" }) -join ' ').Trim() }
    catch { return '' }
}

function Report($name, $ok, $detail) {
    if ($ok) { Write-Host ("[PASS] {0,-20} {1}" -f $name, $detail) -ForegroundColor Green }
    else {
        Write-Host ("[FAIL] {0,-20} {1}" -f $name, $detail) -ForegroundColor Red
        $script:failed++
    }
}

$java = Get-Text 'java' @('-version')
Report 'Java 21' ($java -match 'version "21') $java

$javac = Get-Text 'javac' @('-version')
Report 'javac 21' ($javac -match 'javac 21') $javac

$javaHomeOk = $false
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $javaHomeOk = (Get-Text "$env:JAVA_HOME\bin\javac.exe" @('-version')) -match 'javac 21'
}
Report 'JAVA_HOME' $javaHomeOk "$env:JAVA_HOME"

$node = Get-Text 'node' @('--version')
Report 'Node.js 24' ($node -match '^v24\.') $node

$npm = Get-Text 'npm.cmd' @('--version')
Report 'npm' ($npm -match '^\d+\.') $npm

$python = Get-Text 'py' @('-3.13', '--version')
if ($python -notmatch 'Python 3\.13') { $python = Get-Text 'python' @('--version') }
Report 'Python 3.13' ($python -match 'Python 3\.13') $python

$git = Get-Text 'git' @('--version')
Report 'Git' ($git -match 'git version') $git

$psql = Get-ChildItem 'C:\Program Files\PostgreSQL\*\bin\psql.exe' -ErrorAction SilentlyContinue |
    Sort-Object { [int]$_.Directory.Parent.Name } -Descending | Select-Object -First 1
$pgVersion = ''
if ($psql) { $pgVersion = Get-Text $psql.FullName @('--version') }
Report 'PostgreSQL 17/18' ($pgVersion -match '\) (17|18)\.') $pgVersion

$service = Get-Service 'postgresql*' -ErrorAction SilentlyContinue |
    Where-Object { $_.Status -eq 'Running' } | Select-Object -First 1
Report 'PostgreSQL service' ($null -ne $service) "$($service.Name)"

Write-Host "`n--- Information only ---"
$os = Get-CimInstance Win32_OperatingSystem
Write-Host ("RAM free: {0:N1} GB of {1:N1} GB" -f ($os.FreePhysicalMemory / 1MB), ($os.TotalVisibleMemorySize / 1MB))
Write-Host ("C: free disk: {0:N1} GB" -f ((Get-PSDrive C).Free / 1GB))
foreach ($port in 5432, 8080, 5173, 8000) {
    $used = Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
    $state = if ($used) { 'in use' } else { 'free' }
    Write-Host "Port ${port}: $state"
}
Write-Host "`nFailed checks: $script:failed"
