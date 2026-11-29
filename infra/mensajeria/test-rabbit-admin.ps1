$ErrorActionPreference = 'Stop'
$envFile = Join-Path $PSScriptRoot '.env'
if (!(Test-Path -LiteralPath $envFile)) { throw 'Ejecuta initialize-local.ps1 primero.' }
$mapping = @{ RABBITMQ_USERNAME = 'RABBITMQ_ADMIN_USERNAME'; RABBITMQ_PASSWORD = 'RABBITMQ_ADMIN_PASSWORD' }
$previous = @{}
foreach ($key in $mapping.Values) { $previous[$key] = [Environment]::GetEnvironmentVariable($key, 'Process') }
try {
    foreach ($line in Get-Content -LiteralPath $envFile) {
        $parts = $line.Split('=', 2)
        if ($parts.Length -eq 2 -and $mapping.ContainsKey($parts[0])) {
            [Environment]::SetEnvironmentVariable($mapping[$parts[0]], $parts[1], 'Process')
        }
    }
    Push-Location (Join-Path $PSScriptRoot '../..')
    try {
        & mvn -B -ntp -pl ms-mensajeria-admin '-Dbanco.rabbit.admin.integration=true' '-Dtest=RabbitAdminIntegrationTest' test
        if ($LASTEXITCODE -ne 0) { throw 'Fallo la prueba de administracion real.' }
    } finally { Pop-Location }
} finally {
    foreach ($key in $mapping.Values) { [Environment]::SetEnvironmentVariable($key, $previous[$key], 'Process') }
}
