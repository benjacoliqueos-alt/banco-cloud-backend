"""Genera configuracion privada de Keycloak en EC2. No inicia Docker."""
import getpass
import json
import os
from pathlib import Path
import secrets
import shutil

def main():
    if os.name != 'posix':
        raise SystemExit('Ejecutar en EC2 Linux.')
    os.umask(0o077)
    root = Path.home() / 'banco-cloud-ep3/infra-aws/keycloak'
    root.mkdir(parents=True, exist_ok=True)
    if (root / 'compose.yaml').exists():
        raise SystemExit('La configuracion ya existe. No se reemplazaron claves ni archivos.')
    ca = Path.home() / '.postgresql/global-bundle.pem'
    if not ca.is_file():
        raise SystemExit('Falta el certificado RDS descargado anteriormente.')
    password = getpass.getpass('Contrasena de la BASE DE DATOS banco_keycloak: ')
    confirm = getpass.getpass('Repite la misma contrasena: ')
    if not password or password != confirm or any(c in password for c in '\r\n\x00'):
        raise SystemExit('Contrasenas vacias, distintas o invalidas. No se genero configuracion.')
    origin = 'https://auth.18-232-96-64.sslip.io'
    host = 'banco-cloud-ep3-db.c2hfnd55dizt.us-east-1.rds.amazonaws.com'
    accounts_file = root / 'cuentas-aws.json'
    if accounts_file.exists():
        accounts = json.loads(accounts_file.read_text())
    else:
        accounts = {k: {'username': u, 'password': secrets.token_urlsafe(24)} for k,u in
                    [('keycloak','bootstrap-admin'),('admin','admin-aws'),('cliente','cliente-aws')]}
        accounts_file.write_text(json.dumps(accounts, indent=2))
    def mapper(name, kind, config):
        return dict(name=name, protocol='openid-connect', protocolMapper=kind, config=config)
    scope = dict(name='banco-cloud-access', protocol='openid-connect',
        attributes={'include.in.token.scope':'true'}, protocolMappers=[
        mapper('subject','oidc-sub-mapper',{'access.token.claim':'true','introspection.token.claim':'true'}),
        mapper('audiencia-banco','oidc-audience-mapper',{'included.client.audience':'banco-cloud-api','access.token.claim':'true','id.token.claim':'false'}),
        mapper('roles-banco','oidc-usermodel-client-role-mapper',{'usermodel.clientRoleMapping.clientId':'banco-cloud-api','claim.name':'resource_access.banco-cloud-api.roles','jsonType.label':'String','multivalued':'true','access.token.claim':'true','id.token.claim':'false'}),
        mapper('usuario','oidc-usermodel-property-mapper',{'user.attribute':'username','claim.name':'preferred_username','jsonType.label':'String','access.token.claim':'true','id.token.claim':'true'})])
    realm = dict(realm='banco-cloud',enabled=True,sslRequired='external',registrationAllowed=False,
        roles={'client':{'banco-cloud-api':[{'name':'ADMIN'},{'name':'CLIENTE'}]}},clientScopes=[scope],
        clients=[dict(clientId='banco-cloud-api',enabled=True,protocol='openid-connect',bearerOnly=True),
            dict(clientId='banco-cloud-frontend',enabled=True,protocol='openid-connect',publicClient=True,
                standardFlowEnabled=True,directAccessGrantsEnabled=False,rootUrl=origin,baseUrl=origin+'/',
                redirectUris=[origin+'/*'],webOrigins=[origin],defaultClientScopes=['banco-cloud-access'],
                attributes={'pkce.code.challenge.method':'S256','post.logout.redirect.uris':origin+'/*'})],users=[])
    for key,role in [('admin','ADMIN'),('cliente','CLIENTE')]:
        account=accounts[key]
        realm['users'].append(dict(username=account['username'],enabled=True,emailVerified=True,
            firstName=key.capitalize(),lastName='AWS',email=key+'@example.test',
            credentials=[dict(type='password',value=account['password'],temporary=False)],
            clientRoles={'banco-cloud-api':[role]}))
    # Los archivos montados deben ser legibles por UID 1000 del contenedor.
    # El directorio padre 0700 impide que otros usuarios del host los recorran.
    realm_file=root/'banco-cloud-realm.json'
    realm_file.write_text(json.dumps(realm,indent=2)); realm_file.chmod(0o644)
    shutil.copyfile(ca,root/'global-bundle.pem'); (root/'global-bundle.pem').chmod(0o644)
    env = {'KC_DB':'postgres','KC_DB_URL':f'jdbc:postgresql://{host}:5432/keycloak?sslmode=verify-full&sslrootcert=/opt/keycloak/conf/global-bundle.pem',
        'KC_DB_USERNAME':'banco_keycloak','KC_DB_PASSWORD':password,
        'KC_DB_POOL_INITIAL_SIZE':'1','KC_DB_POOL_MIN_SIZE':'1','KC_DB_POOL_MAX_SIZE':'5',
        'KC_BOOTSTRAP_ADMIN_USERNAME':accounts['keycloak']['username'],
        'KC_BOOTSTRAP_ADMIN_PASSWORD':accounts['keycloak']['password'],
        'KC_HOSTNAME':origin,'KC_HTTP_ENABLED':'true','KC_PROXY_HEADERS':'xforwarded',
        'JAVA_OPTS_KC_HEAP':'-Xms128m -Xmx768m'}
    (root/'keycloak.env').write_text(''.join(k+'='+v+'\n' for k,v in env.items()))
    compose={'name':'banco-cloud-ep3-aws-identidad','services':{'keycloak':{
        'image':'quay.io/keycloak/keycloak:26.7.3','command':['start','--import-realm'],
        'restart':'unless-stopped','env_file':[{'path':'./keycloak.env','format':'raw'}],
        'ports':['127.0.0.1:8080:8080'], 'mem_limit':'1536m',
        'volumes':['./banco-cloud-realm.json:/opt/keycloak/data/import/banco-cloud-realm.json:ro',
                   './global-bundle.pem:/opt/keycloak/conf/global-bundle.pem:ro'],
        'logging':{'driver':'json-file','options':{'max-size':'10m','max-file':'3'}}}}}
    (root/'compose.yaml').write_text(json.dumps(compose,indent=2))
    print('Configuracion preparada en',root)
    print('Claves nuevas del portal y consola guardadas en cuentas-aws.json privado.')
    print('Origen previsto:',origin)
    print('Falta iniciar Keycloak y configurar HTTPS antes de abrir el banco.')

if __name__ == '__main__':
    main()
