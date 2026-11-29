"""Preparar RabbitMQ en EC2 sin publicar claves en la terminal."""
from pathlib import Path
import os
import secrets

if os.name != 'posix':
    raise SystemExit('Ejecutar en EC2 Linux, no en Windows.')
os.umask(0o077)
root = Path.home() / 'banco-cloud-ep3' / 'infra-aws' / 'rabbitmq'
root.mkdir(parents=True, exist_ok=True)
env = root / '.env'
if not env.exists():
    with env.open('x', encoding='utf-8') as f:
        f.write('RABBITMQ_USERNAME=banco_broker_admin\n')
        f.write('RABBITMQ_PASSWORD=' + secrets.token_urlsafe(32) + '\n')
    env.chmod(0o600)
compose = root / 'compose.yaml'
content = '''name: banco-cloud-ep3-aws-broker
services:
  rabbitmq:
    image: rabbitmq:4.2-management-alpine
    hostname: banco-cloud-ep3-aws-rabbitmq
    restart: unless-stopped
    environment:
      RABBITMQ_DEFAULT_USER: ${RABBITMQ_USERNAME:?Falta usuario}
      RABBITMQ_DEFAULT_PASS: ${RABBITMQ_PASSWORD:?Falta password}
      RABBITMQ_DEFAULT_VHOST: banco-cloud
    ports:
      - "127.0.0.1:5674:5672"
      - "127.0.0.1:15674:15672"
    volumes:
      - rabbitmq-data:/var/lib/rabbitmq
    mem_limit: 768m
    healthcheck:
      test: ["CMD", "rabbitmq-diagnostics", "-q", "check_running"]
      interval: 10s
      timeout: 10s
      retries: 12
      start_period: 30s
    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"
volumes:
  rabbitmq-data:
'''
if compose.exists() and compose.read_text(encoding='utf-8') != content:
    raise SystemExit('Ya existe un Compose diferente. Revisarlo antes de reemplazar.')
compose.write_text(content, encoding='utf-8')
print('Configuracion preparada en', root)
print('Credenciales conservadas en .env privado. No se han iniciado contenedores.')
print('La cuenta inicial es de administracion. Preparar cuentas de aplicacion separadas antes de conectar Java.')
