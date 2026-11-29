# Ejecución reproducible de la evaluación Kafka

## Requisitos y puertos

Java 17, Maven 3.9, Node 24 y Docker Desktop con contenedores Linux. El clúster de pruebas usa varios GB de memoria; detener entornos de otros proyectos solo si su propietario lo autoriza.

| Componente | Puerto local |
|---|---:|
| Angular | 4200 |
| Keycloak | 8080 |
| Beneficios / Usuarios / Inscripciones | 8081 / 8082 / 8083 |
| BFF / administrador RabbitMQ | 8084 / 8085 |
| Analítica / administrador Kafka | 8086 / 8087 |
| Kafka UI | 8090 |
| PostgreSQL | 5435 |
| RabbitMQ AMQP / administración | 5674 / 15674 |
| Brokers Kafka | 19092 / 19093 / 19094 |

No ejecutar simultáneamente el entorno anterior del banco en estos mismos puertos. Los nombres de proyecto y los volúmenes de esta evaluación empiezan con `banco-cloud-ev5`.

## 1. Compilar y probar

Desde la carpeta backend:

```powershell
mvn.cmd -B -ntp verify
```

Las pruebas normales usan H2 y dobles donde corresponde. No necesitan credenciales cloud. Dos pruebas RabbitMQ heredadas son optativas y se omiten en esta ejecución; sus scripts están en `infra/mensajeria/`.

Desde la carpeta frontend:

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run build
```

La compilación no necesita descargar las fuentes de Google. El navegador puede usar sus fuentes alternativas si no hay red.

## 2. Preparar infraestructura local

Desde backend, en PowerShell 7:

```powershell
./infra/local/initialize.ps1
./infra/mensajeria/initialize-local.ps1
docker compose -f infra/local/compose.yaml up -d
docker compose -f infra/mensajeria/compose.local.yaml up -d
docker compose -f infra/kafka/compose.yaml up -d
```

Los inicializadores generan credenciales aleatorias en `.env` y `secrets/`, excluidos de Git. No imprimirlos en evidencias. Si ya existen, se conservan. El SQL inicial de PostgreSQL se ejecuta solamente en un volumen nuevo; en una base existente aplicar la migración aditiva `002-streaming.sql` al esquema propietario.

Esperar a que estén saludables los tres brokers y ambos nodos RabbitMQ; `init-topics` debe terminar con código 0. Kafka UI se publica en http://localhost:8090. Los scripts shell deben conservar finales de línea LF; `.gitattributes` lo establece.

```powershell
docker compose -f infra/kafka/compose.yaml ps
docker compose -f infra/mensajeria/compose.local.yaml exec -T rabbit1 rabbitmqctl cluster_status
./infra/kafka/inspect.ps1
```

La lista `Running Nodes` de RabbitMQ debe contener rabbit@rabbit1 y rabbit@rabbit2. Dos contenedores saludables por separado no prueban que formen un clúster.

Los brokers tienen recuperación automática ante salida con error y 60 segundos de apagado ordenado. Esto permite reintentar el arranque si ZooKeeper todavía conserva el registro de una sesión anterior. Un `stop` explícito conserva el broker detenido. Véase la [referencia de servicios de Docker Compose](https://docs.docker.com/reference/compose-file/services/).

## 3. Iniciar aplicaciones

```powershell
./infra/local/start-services.ps1
```

Este script usa la base PostgreSQL local, activa `streaming` en beneficios y `messaging,streaming` en inscripciones, y mantiene los servicios en loopback. Revisar sus logs en `infra/local/logs`; un PID iniciado por sí solo no prueba disponibilidad. Se puede iniciar un módulo puntual con `-Only ms-kafka-admin`.

Desde frontend:

```powershell
npm.cmd start
```

Abrir http://localhost:4200. Las cuentas ficticias de prueba están en el archivo privado `backend/infra/local/secrets/cuentas-locales.json`. Usar ADMIN para crear beneficios y ver las páginas Analítica y Kafka, y CLIENTE para solicitar acceso e inscribirse. El administrador aprueba el acceso del cliente.

## 4. Pruebas integrales

Desde frontend, con todos los servicios disponibles y Microsoft Edge instalado:

```powershell
node e2e/local-flow.mjs
node e2e/streaming-flow.mjs
node e2e/resilience-flow.mjs
node e2e/rebalance-flow.mjs
```

La primera prueba recorre el banco y RabbitMQ. La segunda comprueba login, permisos, eventos reales, administración Kafka, grupos y pantallas. La tercera inyecta mensajes defectuosos y duplicados de prueba, detiene temporalmente `kafka1` y `zk1`, verifica continuidad con ISR=2 y los vuelve a iniciar. Ejecutarla solo en este entorno local, sin otras pruebas generando inscripciones simultáneamente. Las capturas y resultados se guardan bajo `frontend/tmp/`.

La cuarta inicia una segunda instancia real de ms-analitica en el puerto 18086, comprueba nuevas asignaciones y consumo, la detiene y verifica que el grupo original recupera todas las particiones. Necesita Java disponible y el JAR compilado. Todas estas pruebas crean datos ficticios de demostración; no ejecutarlas contra producción.

## 5. Detener y conservar datos

```powershell
./infra/local/stop-services.ps1
docker compose -f infra/kafka/compose.yaml stop
docker compose -f infra/mensajeria/compose.local.yaml stop
docker compose -f infra/local/compose.yaml stop
```

Detener Angular con Ctrl+C en su terminal. No usar `down -v` para un entorno con datos que se quieran conservar. En Windows, detener el servicio Java correspondiente antes de volver a empaquetar su JAR: el archivo en ejecución puede estar bloqueado.

## Configuración cloud pendiente

Las aplicaciones aceptan `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KEYCLOAK_ISSUER`, `KEYCLOAK_JWKS` y las URLs de servicios. El BFF acepta además `ANALITICA_URL` y `KAFKA_ADMIN_URL`. Los productores y el consumidor reciben `KAFKA_BOOTSTRAP_SERVERS`. El nombre anunciado de los brokers debe ser resoluble desde las aplicaciones.

Aplicar `infra/aws/002-streaming.sql` en las bases/esquemas correspondientes y configurar las rutas `/api/analitica/*` y `/api/kafka/*` en API Manager con el mismo control JWT. Mantener las interfaces de administración y los brokers en redes privadas o acceso local por túnel. Confirmar variables y destinos del laboratorio actual: los scripts AWS heredados corresponden a la evaluación anterior y no despliegan automáticamente los módulos Kafka.

No hay un despliegue cloud verificado de esta versión todavía.
