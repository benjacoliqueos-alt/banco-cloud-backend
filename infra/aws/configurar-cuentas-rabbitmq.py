"""Ejecutar como ec2-user. Crea cuentas de aplicacion y conserva claves privadas."""
import base64
import json
import os
from pathlib import Path
import secrets
import urllib.request
import urllib.error

def main():
    if os.name != 'posix':
        raise SystemExit('Ejecutar en EC2 Linux.')
    os.umask(0o077)
    root = Path.home() / 'banco-cloud-ep3/infra-aws/rabbitmq'
    env = dict(line.split('=', 1) for line in (root / '.env').read_text().splitlines()
               if '=' in line and not line.startswith('#'))
    secret_file = root / 'cuentas-servicios.json'
    if secret_file.exists():
        accounts = json.loads(secret_file.read_text())
    else:
        accounts = {
            'inscripciones': {'username': 'banco_eventos', 'password': secrets.token_urlsafe(32)},
            'administracion': {'username': 'banco_panel', 'password': secrets.token_urlsafe(32)},
        }
        with secret_file.open('x') as f:
            json.dump(accounts, f, indent=2)
    secret_file.chmod(0o600)
    auth = base64.b64encode((env['RABBITMQ_USERNAME'] + ':' + env['RABBITMQ_PASSWORD']).encode()).decode()
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    def request(method, path, payload=None):
        data = json.dumps(payload).encode() if payload is not None else None
        req = urllib.request.Request('http://127.0.0.1:15674/api/' + path, data=data,
            headers={'Authorization': 'Basic ' + auth, 'Content-Type': 'application/json'}, method=method)
        with opener.open(req, timeout=15) as response:
            body = response.read()
            return json.loads(body) if body else None
    policies = {
        'inscripciones': ('', r'^banco\.inscripciones\.(v1|comprobantes\.v1|dlx\.v1|comprobantes\.dlq\.v1)$'),
        'administracion': ('management', r'^banco\.admin\.[A-Za-z0-9][A-Za-z0-9._-]{0,79}$'),
    }
    for purpose, (tags, pattern) in policies.items():
        account = accounts[purpose]
        username = account['username']
        request('PUT', 'users/' + username, {'password': account['password'], 'tags': tags})
        permissions = dict(configure=pattern, write=pattern, read=pattern)
        request('PUT', 'permissions/banco-cloud/' + username, permissions)
        saved = request('GET', 'permissions/banco-cloud/' + username)
        if any(saved.get(k) != v for k, v in permissions.items()):
            raise SystemExit('No coinciden los permisos de ' + username)
        print('OK:', username, '- permisos verificados en banco-cloud')
    print('Claves guardadas en', secret_file)
    print('No se han conectado todavia los servicios Java ni probado el flujo AMQP.')

if __name__ == '__main__':
    try:
        main()
    except urllib.error.HTTPError as e:
        raise SystemExit('RabbitMQ rechazo la operacion. Codigo HTTP: ' + str(e.code))
    except urllib.error.URLError:
        raise SystemExit('No se pudo conectar con RabbitMQ en 127.0.0.1:15674. Revisar compose ps.')
