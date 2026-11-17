# Always launch the current packaged backend. Do not terminate another running server.
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue) {
    Write-Host '8080 is occupied. Stop the old backend in its terminal with Ctrl+C, then run this script again.'
    exit 1
}
& java -jar "$PSScriptRoot\target\crm-backend-0.0.1-SNAPSHOT.jar" --server.port=8080
