$ErrorActionPreference = 'Stop'
$envPath = Join-Path $PSScriptRoot '.env'
if (Test-Path -LiteralPath $envPath) {
    $realmPath=Join-Path $PSScriptRoot 'secrets/banco-cloud-realm.json'
    if(Test-Path -LiteralPath $realmPath){
        $existing=Get-Content -LiteralPath $realmPath -Raw | ConvertFrom-Json
        $existingScope=$existing.clientScopes | Where-Object { $_.name -eq 'banco-cloud-access' }
        if($existingScope -and !($existingScope.protocolMappers | Where-Object { $_.protocolMapper -eq 'oidc-sub-mapper' })) {
            $existingScope.protocolMappers=@($existingScope.protocolMappers)+@(@{name='subject';protocol='openid-connect';protocolMapper='oidc-sub-mapper';config=@{'access.token.claim'='true';'introspection.token.claim'='true'}})
            [IO.File]::WriteAllText($realmPath,($existing | ConvertTo-Json -Depth 20),(New-Object System.Text.UTF8Encoding($false)))
            Write-Host 'Plantilla de importacion actualizada con sub. Un realm ya importado requiere actualizar su mapper por Admin API.'
        }
    }
    Write-Host 'Credenciales existentes conservadas.'; exit 0
}
function New-Password {
    $bytes = New-Object byte[] 24
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [Convert]::ToBase64String($bytes)
}
$db = New-Password
$kc = New-Password
$admin = New-Password
$cliente = New-Password
$clientRoles = @(
    @{name='ADMIN';description='Administrador del banco'},
    @{name='CLIENTE';description='Cliente del banco'}
)
$scope = @{name='banco-cloud-access';protocol='openid-connect';attributes=@{ 'include.in.token.scope'='true' };protocolMappers=@(
    @{name='subject';protocol='openid-connect';protocolMapper='oidc-sub-mapper';config=@{'access.token.claim'='true';'introspection.token.claim'='true'}},
    @{name='audiencia-banco';protocol='openid-connect';protocolMapper='oidc-audience-mapper';config=@{'included.client.audience'='banco-cloud-api';'access.token.claim'='true';'id.token.claim'='false'}},
    @{name='roles-banco';protocol='openid-connect';protocolMapper='oidc-usermodel-client-role-mapper';config=@{'usermodel.clientRoleMapping.clientId'='banco-cloud-api';'claim.name'='resource_access.banco-cloud-api.roles';'jsonType.label'='String';multivalued='true';'access.token.claim'='true';'id.token.claim'='false'}},
    @{name='usuario';protocol='openid-connect';protocolMapper='oidc-usermodel-property-mapper';config=@{'user.attribute'='username';'claim.name'='preferred_username';'jsonType.label'='String';'access.token.claim'='true';'id.token.claim'='true'}}
)}
$realm = @{
    realm='banco-cloud';enabled=$true;sslRequired='external';registrationAllowed=$false
    roles=@{client=@{'banco-cloud-api'=$clientRoles}}
    clientScopes=@($scope)
    clients=@(
        @{clientId='banco-cloud-api';enabled=$true;protocol='openid-connect';bearerOnly=$true},
        @{clientId='banco-cloud-frontend';enabled=$true;protocol='openid-connect';publicClient=$true;standardFlowEnabled=$true;directAccessGrantsEnabled=$false;rootUrl='http://localhost:4200';baseUrl='http://localhost:4200/';redirectUris=@('http://localhost:4200/*');webOrigins=@('http://localhost:4200');defaultClientScopes=@('banco-cloud-access');attributes=@{'pkce.code.challenge.method'='S256';'post.logout.redirect.uris'='http://localhost:4200/*'}}
    )
    users=@(
        @{username='admin-local';enabled=$true;firstName='Admin';lastName='Local';email='admin@example.test';emailVerified=$true;credentials=@(@{type='password';value=$admin;temporary=$false});clientRoles=@{'banco-cloud-api'=@('ADMIN')}},
        @{username='cliente-local';enabled=$true;firstName='Cliente';lastName='Local';email='cliente@example.test';emailVerified=$true;credentials=@(@{type='password';value=$cliente;temporary=$false});clientRoles=@{'banco-cloud-api'=@('CLIENTE')}}
    )
}
$secrets = Join-Path $PSScriptRoot 'secrets'
New-Item -ItemType Directory -Path $secrets -Force | Out-Null
$utf8 = New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText((Join-Path $secrets 'banco-cloud-realm.json'),($realm | ConvertTo-Json -Depth 20),$utf8)
[IO.File]::WriteAllText((Join-Path $secrets 'cuentas-locales.json'),(@{admin=@{username='admin-local';password=$admin};cliente=@{username='cliente-local';password=$cliente}} | ConvertTo-Json -Depth 4),$utf8)
[IO.File]::WriteAllLines($envPath,@("LOCAL_DB_PASSWORD=$db","LOCAL_KC_PASSWORD=$kc"),$utf8)
Write-Host 'Entorno nuevo preparado. Claves locales en secrets/ y .env, excluidos de Git. No compartir.'
