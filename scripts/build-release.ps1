# Builds one runnable jar containing the backend and the screens.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$static = Join-Path $root 'backend\src\main\resources\static'

function Assert-Ok($step) { if ($LASTEXITCODE -ne 0) { throw "$step failed" } }

Push-Location (Join-Path $root 'frontend')
try {
    npm.cmd ci; Assert-Ok 'npm ci'
    npm.cmd test; Assert-Ok 'Frontend tests'
    npm.cmd run build; Assert-Ok 'Frontend build'
} finally { Pop-Location }

Push-Location (Join-Path $root 'backend')
try {
    if (Test-Path $static) { Remove-Item $static -Recurse -Force }
    New-Item -ItemType Directory $static | Out-Null
    Copy-Item (Join-Path $root 'frontend\dist\*') $static -Recurse
    .\mvnw.cmd clean package; Assert-Ok 'Backend build'
} finally {
    if (Test-Path $static) { Remove-Item $static -Recurse -Force }
    Pop-Location
}
Write-Host 'Release built in backend\target' -ForegroundColor Green
