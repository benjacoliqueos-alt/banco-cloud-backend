$ErrorActionPreference = 'Stop'
$envFile = Join-Path $PSScriptRoot '.env'
if (!(Test-Path -LiteralPath $envFile)) { throw 'Ejecuta initialize-local.ps1 primero.' }
$keys = @('RABBITMQ_USERNAME', 'RABBITMQ_PASSWORD')
$previous = @{}
foreach ($key in $keys) { $previous[$key] = [Environment]::GetEnvironmentVariable($key, 'Process') }
try {
    foreach ($line in Get-Content -LiteralPath $envFile) {
        $parts = $line.Split('=', 2)
        if ($parts.Length -eq 2 -and $keys -contains $parts[0]) {
            [Environment]::SetEnvironmentVariable($parts[0], $parts[1], 'Process')
        }
    }
    Push-Location (Join-Path $PSScriptRoot '../..')
    try {
        & mvn -B -ntp -pl ms-inscripciones '-Dbanco.rabbit.integration=true' '-Dtest=RabbitFlowTest' test
        if ($LASTEXITCODE -ne 0) { throw 'Fallo la prueba de mensajeria real.' }
    } finally { Pop-Location }
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key, $previous[$key], 'Process') }
}
