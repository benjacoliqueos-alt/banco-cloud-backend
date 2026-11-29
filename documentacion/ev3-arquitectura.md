# Evaluación 3: streaming y analítica en Banco Cloud

## Alcance

El encargo EP5 vale 12% de la asignatura, se entrega en parejas y exige código Spring Boot y Angular en GitHub. La presentación EP6 vale 18%, se expone en grupo con evaluación individual y dura entre 5 y 10 minutos. Esta implementación prepara primero el encargo. No confundir el número de evaluación del curso con los nombres EP5/EP6 de las pautas.

## Recorrido de negocio

```mermaid
flowchart LR
  U[Angular + OIDC / PKCE] --> G[API Manager en cloud]
  G --> B[BFF: JWT y roles]
  B --> BE[ms-beneficios]
  B --> IN[ms-inscripciones]
  BE --> OB[(BD beneficios + outbox Kafka)]
  IN --> OI[(BD inscripciones + dos outbox)]
  OI --> R[RabbitMQ: comprobantes]
  R --> C[(Comprobante persistente)]
  OB --> KB[banco.beneficios.v1]
  OI --> KI[banco.inscripciones.v1]
  KB --> A[ms-analitica]
  KI --> A
  A --> DB[(Proyecciones analíticas y auditoría)]
  B --> A
  B --> KA[ms-kafka-admin / AdminClient]
```

En local Angular llama al BFF por su proxy `/api`. La ruta por API Manager debe verificarse en el laboratorio cloud; el diagrama muestra el destino de despliegue, no evidencia de que esté activo.

## Dos casos de uso

1. **Demanda de beneficios:** cada nueva inscripción publica un `InscripcionRegistrada`. Analítica persiste una fila por `inscripcionId`, agrega el total por beneficio y expone `/api/analitica/resumen`. Angular consulta cada cinco segundos. La decisión de inscripción sigue siendo síncrona y autoritativa en el servicio de negocio; la vista analítica tiene consistencia eventual.
2. **Catálogo actualizado:** crear un beneficio, asignarle categoría o cambiar su disponibilidad publica un `BeneficioActualizado` con todos los campos necesarios para la proyección. La versión del agregado impide que una reentrega antigua revierta un estado más reciente. Las inscripciones que llegan antes de su catálogo aparecen con catálogo pendiente y se unen al recibir el snapshot.

Un segundo grupo registra una auditoría mínima independiente (eventId, tópico y fecha de recepción). No se transmiten RUT, contraseñas, JWT ni identificación del cliente en estos eventos analíticos.

## Contratos y serialización

| Campo | InscripcionRegistrada | BeneficioActualizado | Finalidad |
|---|---|---|---|
| schemaVersion | 1 | 1 | Rechazar contratos incompatibles |
| eventId | UUID | UUID | Correlación y deduplicación de auditoría |
| beneficioId | UUID | UUID | Clave Kafka y unión lógica entre proyecciones |
| inscripcionId | UUID | - | Evitar contar una inscripción dos veces |
| occurredAt | Instant | Instant | Momento del evento de negocio |
| aggregateVersion | - | long | No aplicar snapshots antiguos |
| nombre, descuento, disponible, categoriaId | - | Snapshot | Actualizar catálogo sin consultar la BD de otro servicio |

Los DTO son Java records con Bean Validation. `EventCodec` convierte los DTO a JSON UTF-8 y valida al deserializar. Kafka usa `StringSerializer`/`StringDeserializer`, que también permiten conservar el payload original cuando un JSON roto se envía a DLT. No se aceptan nombres de clases enviados por el productor. La key debe coincidir con beneficioId.

## Tópicos y política de conservación

| Tópico | Particiones | Réplicas | min ISR | cleanup.policy | retention.ms | Motivo |
|---|---:|---:|---:|---|---:|---|
| banco.inscripciones.v1 | 3 | 3 | 2 | delete | 604800000 | Ventana de reproducción de siete días; resultados persistentes en BD |
| banco.beneficios.v1 | 3 | 3 | 2 | compact | -1 | Conservar el último snapshot por beneficio sin expiración por tiempo |
| banco.inscripciones.v1.dlt | 3 | 3 | 2 | delete | 1209600000 | Diagnóstico durante catorce días |
| banco.beneficios.v1.dlt | 3 | 3 | 2 | delete | 1209600000 | Diagnóstico durante catorce días |

Hay **dos tópicos de negocio** y dos tópicos técnicos de errores. Compaction no es instantánea: requiere cierre de segmentos y trabajo del limpiador. El catálogo usa `segment.ms=3600000` y `min.cleanable.dirty.ratio=0.1`. La retención de siete días no permite reconstruir indefinidamente todo el historial; para recuperación histórica se necesita respaldo de la BD analítica o un archivo de eventos adicional.

## Disponibilidad y grupos

El Compose define tres ZooKeeper y tres brokers. ZooKeeper mantiene metadatos y coordinación mediante mayoría; no almacena los eventos del negocio. Cada partición tiene un líder y réplicas seguidoras. RF=3 significa tres copias totales, no tres copias adicionales. `acks=all`, `min.insync.replicas=2` y elección no limpia deshabilitada permiten seguir escribiendo con un broker fuera si las dos réplicas restantes están sincronizadas. Con menos de dos ISR la escritura se rechaza para preservar consistencia.

Las tres particiones permiten hasta tres consumidores activos por tópico y grupo. Más consumidores no aumentan ese límite; distribuir varias instancias con el mismo grupo reparte particiones. La key mantiene orden dentro de una partición; no existe orden global entre tópicos ni entre particiones. Una clave muy popular puede concentrar carga. Aumentar particiones cambia la distribución de claves, por eso los tópicos de negocio están protegidos en la API administrativa.

`banco-analitica-v1` procesa las dos proyecciones. `banco-auditoria-v1` recibe los mismos eventos de forma independiente. Cada grupo mantiene sus propios offsets. Los listeners usan concurrencia configurable (tres por defecto) y commit tras completar el registro (`ack-mode=record`, auto-commit deshabilitado). Las escrituras de dominio están separadas de los listeners y son transaccionales.

Tres contenedores en un único equipo toleran fallos de procesos, no la pérdida del equipo. RabbitMQ tiene dos nodos para la pauta previa, pero una cola quorum de dos miembros necesita ambos; no se afirma tolerancia a la pérdida de uno. Una topología productiva necesita distribuir nodos en dominios de fallo y revisar el tamaño del quorum.

## Entrega fiable y errores

La transacción de negocio guarda la entidad y el evento en la outbox Kafka. La inscripción conserva además su outbox RabbitMQ. Un fallo Kafka no revierte una inscripción ya confirmada ni impide el trabajo de RabbitMQ. El publicador toma un lote con bloqueo, espera confirmación y marca la publicación. Si falla, conserva los pendientes y detiene el lote para no adelantar eventos posteriores.

La entrega es **al menos una vez**. Puede haber reenvío si el proceso cae después del ACK del broker y antes del commit de la outbox. La idempotencia del productor no elimina esa ventana entre BD y Kafka: la proyección deduplica por inscripción, la auditoría por eventId y el catálogo por versión. No se promete exactamente una vez entre dos sistemas independientes.

`DefaultErrorHandler` intenta dos reintentos adicionales para errores transitorios. Un contrato inválido pasa directamente a DLT; el registro de log incluye tópico, partición, offset, intento y clase de error, sin imprimir tokens ni datos personales. `DeadLetterPublishingRecoverer` conserva headers de diagnóstico y usa la misma partición en DLT. Si falla la publicación a DLT, se lanza error para no considerar resuelto el mensaje. Los dos grupos pueden generar una entrada DLT cada uno para el mismo evento; hay que distinguir el grupo de origen en los headers.

Los registros publicados de outbox y la auditoría se conservan en esta versión académica. Antes de operación prolongada se debe acordar un trabajo de archivo/limpieza. No hay backfill automático de registros creados antes de activar Kafka.

## Administración y supervisión

`ms-kafka-admin` encapsula `AdminClient`; el controlador se limita a HTTP y validación. Todos los endpoints exigen JWT válido, audiencia, issuer, expiración, scope `banco-cloud-access` y rol ADMIN. El BFF repite la validación.

| Método y ruta (desde el frontend) | Función |
|---|---|
| GET /api/kafka/cluster | Brokers y clusterId |
| GET /api/kafka/topics | Lista de tópicos del banco |
| GET /api/kafka/topics/{name} | Líderes, particiones, réplicas, ISR y configuración |
| POST /api/kafka/topics | Crear `banco.admin.*` con límites validados |
| PATCH /api/kafka/topics/{name}/config | Modificar retención y limpieza |
| PATCH /api/kafka/topics/{name}/partitions | Aumentar particiones, nunca reducirlas |
| DELETE /api/kafka/topics/{name} | Eliminar un tópico administrativo |
| GET /api/kafka/groups | Listar grupos del banco |
| GET /api/kafka/groups/{id} | Estado, miembros, asignación, offsets y lag |
| POST /api/kafka/groups/{id}/reset?topic=... | Reproducir un tópico administrativo en un grupo inactivo `banco-demo-*` |

El lag se calcula como offset final menos offset confirmado. Es distancia de offsets; con compactación no equivale necesariamente a cantidad exacta de mensajes. Lag creciente sugiere errores, lentitud o capacidad insuficiente. ISR menor que réplicas muestra degradación; líderes ausentes indican particiones no disponibles. Kafka UI complementa la API con navegación de mensajes y su metadata. Solo se expone en loopback; no publicar interfaces de administración ni brokers PLAINTEXT directamente a Internet.

## Referencias técnicas

- [Apache Kafka: migración a 4.0](https://kafka.apache.org/40/getting-started/upgrade/): 4.x elimina ZooKeeper; esta evaluación lo exige, por lo que el Compose fija la línea Kafka 3.9 mediante Confluent Platform 7.9.11.
- [Configuración Docker de Confluent 7.9](https://docs.confluent.io/platform/7.9/installation/docker/config-reference.html).
- [Spring for Apache Kafka: manejo de errores](https://docs.spring.io/spring-kafka/reference/kafka/annotation-error-handling.html).

Los documentos anteriores de `documentacion/fase*` describen antecedentes. Para esta entrega prevalecen los archivos `ev3-*` y las evidencias de esta carpeta.
