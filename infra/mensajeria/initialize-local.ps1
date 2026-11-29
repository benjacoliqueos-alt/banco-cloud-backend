$ErrorActionPreference='Stop'
$path=Join-Path $PSScriptRoot '.env'
if(Test-Path -LiteralPath $path){Write-Host 'Credenciales existentes conservadas.';exit 0}
function New-Secret { $b=New-Object byte[] 32;[Security.Cryptography.RandomNumberGenerator]::Fill($b);return [Convert]::ToHexString($b) }
$lines=@('RABBITMQ_USERNAME=banco-local',('RABBITMQ_PASSWORD='+(New-Secret)),('RABBITMQ_ERLANG_COOKIE='+(New-Secret)))
[IO.File]::WriteAllLines($path,$lines,[Text.UTF8Encoding]::new($false))
Write-Host 'Credenciales generadas en .env, excluido de Git.'
