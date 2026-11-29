param([string[]]$Only=@())
$ErrorActionPreference = 'Stop'
$backend = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$logs = Join-Path $PSScriptRoot 'logs'
$javaTemp = [IO.Path]::GetFullPath((Join-Path $backend '../../tmp'))
New-Item -ItemType Directory -Path $javaTemp -Force | Out-Null
New-Item -ItemType Directory -Path $logs -Force | Out-Null
$settings = @{}
foreach ($file in @((Join-Path $PSScriptRoot '.env'),(Join-Path $PSScriptRoot '../mensajeria/.env'))) {
    foreach ($line in Get-Content -LiteralPath $file) {
        $pair=$line.Split('=',2)
        if ($pair.Length -eq 2) { $settings[$pair[0]]=$pair[1] }
    }
}
$values = @{
    DB_USERNAME='banco_local';DB_PASSWORD=$settings.LOCAL_DB_PASSWORD
    RABBITMQ_USERNAME=$settings.RABBITMQ_USERNAME;RABBITMQ_PASSWORD=$settings.RABBITMQ_PASSWORD
    RABBITMQ_ADMIN_USERNAME=$settings.RABBITMQ_USERNAME;RABBITMQ_ADMIN_PASSWORD=$settings.RABBITMQ_PASSWORD
    KEYCLOAK_ISSUER='http://localhost:8080/realms/banco-cloud'
    KEYCLOAK_JWKS='http://localhost:8080/realms/banco-cloud/protocol/openid-connect/certs'
    SERVER_ADDRESS='127.0.0.1'
    USUARIOS_URL='http://127.0.0.1:8082';BENEFICIOS_URL='http://127.0.0.1:8081';INSCRIPCIONES_URL='http://127.0.0.1:8083';MENSAJERIA_URL='http://127.0.0.1:8085'
    RABBITMQ_HOST='127.0.0.1';RABBITMQ_PORT='5674';RABBITMQ_VHOST='banco-cloud';RABBITMQ_MANAGEMENT_URL='http://127.0.0.1:15674'
    SPRING_JPA_HIBERNATE_DDL_AUTO='validate'
    DB_URL='';SERVER_PORT='';SPRING_PROFILES_ACTIVE=''
}
$previous=@{}
foreach($key in $values.Keys){$previous[$key]=[Environment]::GetEnvironmentVariable($key,'Process')}
$modules=@(
    @{name='ms-usuarios';port=8082;schema='usuarios'},@{name='ms-beneficios';port=8081;schema='beneficios'},
    @{name='ms-inscripciones';port=8083;schema='inscripciones'},@{name='ms-mensajeria-admin';port=8085;schema=''},@{name='bff';port=8084;schema=''},@{name='ms-analitica';port=8086;schema='analitica'},@{name='ms-kafka-admin';port=8087;schema=''}
)
try {
    if($Only.Count -gt 0){$modules=@($modules | Where-Object {$_.name -in $Only})}
    foreach($key in $values.Keys){[Environment]::SetEnvironmentVariable($key,$values[$key],'Process')}
    foreach($module in $modules){
        if(Get-NetTCPConnection -LocalPort $module.port -State Listen -ErrorAction SilentlyContinue){Write-Host "Puerto $($module.port) ocupado: no se inicia otro proceso. Verifica su propietario.";continue}
        $jar=Join-Path $backend "$($module.name)/target/$($module.name)-0.1.0-SNAPSHOT.jar"
        if(!(Test-Path -LiteralPath $jar)){throw "Falta compilar $($module.name). Ejecuta mvn package."}
        $env:DB_URL="jdbc:postgresql://127.0.0.1:5435/banco_local?currentSchema=$($module.schema)"
        $env:SERVER_PORT=[string]$module.port
        $env:SPRING_PROFILES_ACTIVE=if($module.name -eq 'ms-inscripciones'){'messaging,streaming'}elseif($module.name -eq 'ms-beneficios'){'streaming'}else{'default'}
        $process=Start-Process -FilePath (Get-Command java).Source -ArgumentList @('-Xms64m','-Xmx256m',('"-Djdk.net.unixdomain.tmpdir='+$javaTemp+'"'),('"-Djava.io.tmpdir='+$javaTemp+'"'),'-jar',('"'+$jar+'"')) -WorkingDirectory $backend -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $logs "$($module.name).out.log") -RedirectStandardError (Join-Path $logs "$($module.name).err.log")
        Write-Host "$($module.name): proceso $($process.Id) iniciado en puerto $($module.port). Revisar log para confirmar disponibilidad."
    }
} finally {foreach($key in $values.Keys){[Environment]::SetEnvironmentVariable($key,$previous[$key],'Process')}}
