$ErrorActionPreference='Stop'
$backend=(Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
foreach($module in @('ms-usuarios','ms-beneficios','ms-inscripciones','ms-mensajeria-admin','bff','ms-analitica','ms-kafka-admin')) {
    $jar=Join-Path $backend "$module\target\$module-0.1.0-SNAPSHOT.jar"
    foreach($process in Get-CimInstance Win32_Process -Filter "Name='java.exe'") {
        if($process.CommandLine -and $process.CommandLine.Replace('/','\').Contains('"'+$jar.Replace('/','\')+'"')) {
            Stop-Process -Id $process.ProcessId
            Write-Host "$module detenido. Datos conservados."
        }
    }
}
Write-Host 'Este script no detiene Docker ni Angular y no elimina volumenes.'
