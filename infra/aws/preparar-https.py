"""Caddy en Docker con red del host Linux para alcanzar servicios en loopback."""
from pathlib import Path
import json
import os

if os.name != 'posix':
    raise SystemExit('Ejecutar en EC2 Linux.')
root = Path.home() / 'banco-cloud-ep3/infra-aws/proxy'
root.mkdir(parents=True, exist_ok=True)
web = Path.home() / 'banco-cloud-ep3/web'
web.mkdir(parents=True, exist_ok=True)
caddy = '''auth.18-232-96-64.sslip.io {
    encode gzip
    @identidad path /realms/banco-cloud /realms/banco-cloud/* /resources/*
    handle @identidad {
        reverse_proxy 127.0.0.1:8080
    }
    @privado path /admin /admin/* /realms/* /metrics /health /health/*
    handle @privado {
        respond "Not found" 404
    }
    @api path /api /api/*
    handle @api {
        reverse_proxy 127.0.0.1:8084
    }
    handle {
        root * /srv
        try_files {path} /index.html
        file_server
    }
}
'''
compose = {'name':'banco-cloud-ep3-aws-proxy','services':{'caddy':{
    'image':'caddy:2-alpine','network_mode':'host','restart':'unless-stopped',
    'volumes':['./Caddyfile:/etc/caddy/Caddyfile:ro',str(web)+':/srv:ro',
               'caddy-data:/data','caddy-config:/config'],
    'logging':{'driver':'json-file','options':{'max-size':'10m','max-file':'3'}}}},
    'volumes':{'caddy-data':{},'caddy-config':{}}}
for name, content in [('Caddyfile',caddy),('compose.yaml',json.dumps(compose,indent=2))]:
    path=root/name
    if path.exists() and path.read_text() != content:
        raise SystemExit('Archivo diferente ya existente: '+str(path)+'. Revisar antes de reemplazar.')
    path.write_text(content)
print('Proxy preparado en',root)
print('Caddy usa red host: 127.0.0.1 corresponde a EC2, no a una red bridge.')
print('El frontend aun no esta publicado; probar primero el discovery HTTPS de Keycloak.')
