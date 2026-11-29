# RabbitMQ local de la tercera evaluación

Desde esta carpeta:

```powershell
./initialize-local.ps1
docker compose -f compose.local.yaml up -d --wait --wait-timeout 120
docker compose -f compose.local.yaml exec -T rabbit1 rabbitmqctl cluster_status
```

La lista `Running Nodes` debe contener `rabbit@rabbit1` y `rabbit@rabbit2`. El proyecto `banco-cloud-ev5-mensajeria` tiene volúmenes separados de la evaluación anterior. El inicializador de cookies configura el mismo secreto de Erlang en ambos nodos; el segundo nodo descubre al primero. Un contenedor saludable por separado no acredita pertenencia al clúster.

- Panel: http://localhost:15674
- AMQP desde Windows: localhost:5674
- Virtual host: `banco-cloud`
- Credenciales locales: `.env`, excluido de Git.

El flujo de comprobantes conserva productor con outbox, consumidor, reintentos, DLQ y administración protegida. El clúster de dos nodos cumple la cantidad pedida por la pauta, pero no garantiza disponibilidad de colas quorum tras perder uno: una mayoría de dos requiere ambos. No presentarlo como tolerancia completa a un fallo.

Antes de EP6 faltan las otras dos colas de negocio con sus DLQ y el exchange topic. El despliegue cloud está pendiente. Ver [rúbrica](../../documentacion/ev3-rubrica.md) y [resultados](../../documentacion/ev3-verificacion.md).

Para detener y conservar datos:

```powershell
docker compose -f compose.local.yaml stop
```

Las credenciales de administración y de aplicaciones deben separarse para el despliegue. Referencia oficial: https://www.rabbitmq.com/docs/clustering
