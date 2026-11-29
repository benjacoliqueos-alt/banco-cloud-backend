"""Preparar servicios systemd; verificar passwords RDS antes de guardarlas."""
import getpass
import json
import os
from pathlib import Path
import subprocess

def main():
    if os.name != 'posix' or getpass.getuser() != 'ec2-user':
        raise SystemExit('Ejecutar con python3 como ec2-user, sin sudo.')
    os.umask(0o077)
    base=Path.home()/'banco-cloud-ep3'
    backend=base/'banco-cloud-backend'
    runtime=base/'infra-aws/servicios'
    runtime.mkdir(parents=True,exist_ok=True)
    host='banco-cloud-ep3-db.c2hfnd55dizt.us-east-1.rds.amazonaws.com'
    ca=Path.home()/'.postgresql/global-bundle.pem'
    rabbit=json.loads((base/'infra-aws/rabbitmq/cuentas-servicios.json').read_text())
    modules=[('ms-usuarios',8082,'usuarios'),('ms-beneficios',8081,'beneficios'),
             ('ms-inscripciones',8083,'inscripciones'),('ms-mensajeria-admin',8085,None),('bff',8084,None)]
    for name,port,schema in modules:
        jar=backend/name/'target'/f'{name}-0.1.0-SNAPSHOT.jar'
        if not jar.is_file(): raise SystemExit('Falta JAR: '+str(jar))
    saved=runtime/'configuracion-privada.json'
    if saved.exists():
        raise SystemExit('Ya existe configuracion privada. No se reemplazo. Revisar antes de repetir.')
    passwords={}
    for schema in ['usuarios','beneficios','inscripciones']:
        user='banco_'+schema
        pw=getpass.getpass('Contrasena PostgreSQL de '+user+': ')
        env=os.environ.copy();env['PGPASSWORD']=pw
        conn=f'host={host} port=5432 dbname=banco_cloud user={user} sslmode=verify-full sslrootcert={ca} connect_timeout=10'
        result=subprocess.run(['psql',conn,'-w','-v','ON_ERROR_STOP=1','-Atc','SELECT current_user;'],env=env,capture_output=True,text=True,timeout=20)
        if result.returncode or result.stdout.strip()!=user:
            raise SystemExit('No se pudo validar '+user+'. Revisar contrasena y conexion. No se guardo configuracion.')
        passwords[schema]=pw
        print('Conexion RDS verificada:',user)
    issuer='https://auth.18-232-96-64.sslip.io/realms/banco-cloud'
    common={'SERVER_ADDRESS':'127.0.0.1','KEYCLOAK_ISSUER':issuer,
            'KEYCLOAK_JWKS':issuer+'/protocol/openid-connect/certs',
            'USUARIOS_URL':'http://127.0.0.1:8082','BENEFICIOS_URL':'http://127.0.0.1:8081',
            'INSCRIPCIONES_URL':'http://127.0.0.1:8083','MENSAJERIA_URL':'http://127.0.0.1:8085',
            'SPRING_JPA_HIBERNATE_DDL_AUTO':'validate','SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE':'3',
            'SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE':'1'}
    configs={}
    for name,port,schema in modules:
        config=dict(common,SERVER_PORT=str(port),SPRING_PROFILES_ACTIVE='default')
        if schema:
            config.update(DB_USERNAME='banco_'+schema,DB_PASSWORD=passwords[schema],
                DB_URL=f'jdbc:postgresql://{host}:5432/banco_cloud?currentSchema={schema}&sslmode=verify-full&sslrootcert={ca}')
        if name=='ms-inscripciones':
            config.update(SPRING_PROFILES_ACTIVE='messaging',RABBITMQ_HOST='127.0.0.1',RABBITMQ_PORT='5674',
                RABBITMQ_VHOST='banco-cloud',RABBITMQ_USERNAME=rabbit['inscripciones']['username'],
                RABBITMQ_PASSWORD=rabbit['inscripciones']['password'])
        if name=='ms-mensajeria-admin':
            config.update(RABBITMQ_MANAGEMENT_URL='http://127.0.0.1:15674',RABBITMQ_VHOST='banco-cloud',
                RABBITMQ_ADMIN_USERNAME=rabbit['administracion']['username'],
                RABBITMQ_ADMIN_PASSWORD=rabbit['administracion']['password'])
        configs[name]=config
    saved.write_text(json.dumps(configs,indent=2));saved.chmod(0o600)
    launcher=runtime/'ejecutar.py'
    launcher.write_text('''import json, os, sys
from pathlib import Path
root=Path(__file__).resolve().parent
configs=json.loads((root/'configuracion-privada.json').read_text())
name=sys.argv[1]
if name not in configs: raise SystemExit('Servicio desconocido')
os.environ.update(configs[name])
jar=Path.home()/'banco-cloud-ep3/banco-cloud-backend'/name/'target'/(name+'-0.1.0-SNAPSHOT.jar')
os.execv('/usr/bin/java',['java','-Xms64m','-Xmx384m','-jar',str(jar)])
''')
    units=runtime/'units';units.mkdir(exist_ok=True)
    for name,port,schema in modules:
        service='banco-ep3-'+name
        unit=f'''[Unit]
Description=Banco Cloud EP3 {name}
Wants=network-online.target
After=network-online.target docker.service
StartLimitIntervalSec=300
StartLimitBurst=5

[Service]
Type=simple
User=ec2-user
WorkingDirectory={backend}
ExecStart=/usr/bin/python3 {launcher} {name}
Restart=on-failure
RestartSec=15
TimeoutStopSec=45
UMask=0077
NoNewPrivileges=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
'''
        (units/(service+'.service')).write_text(unit)
    print('Configuracion preparada. Claves guardadas en archivo privado; no se imprimieron.')
    print('Unidades systemd en',units)
    print('Todavia no se instalaron ni iniciaron los servicios.')

if __name__=='__main__':
    main()
