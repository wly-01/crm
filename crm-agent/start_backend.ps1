# Start the existing CRM backend with the local Agent key. Does not stop any server.
$ErrorActionPreference = 'Stop'
if (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue) {
    throw '8080 is occupied. Stop the old CRM backend in its own terminal first.'
}
$settings = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path -LiteralPath $settings)) { throw 'Configure crm-agent/.env first.' }
$keyLine = Get-Content -LiteralPath $settings | Where-Object { $_.StartsWith('AGENT_INTERNAL_KEY=') } | Select-Object -First 1
if (-not $keyLine) { throw 'Missing AGENT_INTERNAL_KEY.' }
$env:CRM_AGENT_KEY = $keyLine.Substring('AGENT_INTERNAL_KEY='.Length)
$env:CRM_AGENT_URL = 'http://127.0.0.1:8091'
Set-Location -LiteralPath (Join-Path $PSScriptRoot '..\backend')
& java -jar target/crm-backend-0.0.1-SNAPSHOT.jar --server.port=8080
