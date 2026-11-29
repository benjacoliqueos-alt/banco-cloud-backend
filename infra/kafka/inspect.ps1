$ErrorActionPreference='Stop'
$compose=Join-Path $PSScriptRoot 'compose.yaml'
docker compose -f $compose ps
docker compose -f $compose exec -T kafka1 kafka-topics --bootstrap-server kafka1:29092 --describe
docker compose -f $compose exec -T kafka1 kafka-consumer-groups --bootstrap-server kafka1:29092 --all-groups --describe
if($LASTEXITCODE -ne 0){throw 'No fue posible inspeccionar todos los grupos'}
