# Matriz de trazabilidad del encargo EP5

Fuente: EP5_DSY1107_Estudiante_encargo_ev3.pdf, páginas físicas 3 a 7. Objetivo: demostrar todos los elementos de la columna «Muy buen desempeño». No equivale a una calificación garantizada.

| # | Criterio | Peso | Implementación revisable | Evidencia que debe acompañarla |
|---|---|---:|---|---|
| 1 | Cliente Kafka completo | 12% | Perfiles `application-streaming.yml`, configuración de ms-analitica, Compose con tres brokers | Bootstrap, serializers, ACK, consumo de ambos tópicos y metadata 3/3 |
| 2 | Productores y consumidores en ambos tópicos con DTO | 12% | `InscripcionRegistrada`, `BeneficioActualizado`, `EventCodec`, `AnalyticsListeners` | Crear beneficio, cambiar disponibilidad e inscribirse; observar eventos y resultado |
| 3 | Microservicio administrador | 6% | `ms-kafka-admin`: controlador, servicio y AdminClient separados | Crear, listar, inspeccionar, configurar y eliminar tópico administrativo |
| 4 | Productores correctos y serializers | 14% | Eventos desde servicios de negocio y `StreamingOutbox` | Contratos validados, key correcta, publicación confirmada, fallo conserva pendiente |
| 5 | Consumidores separados del dominio | 14% | `@KafkaListener` delega en `AnalyticsService` transaccional | Proyecciones persistentes, reentrega sin duplicados, versión antigua descartada |
| 6 | Manejo de errores | 12% | Validación, logs contextuales, dos reintentos, DLT y fallo de DLT propagado | JSON roto / contrato inválido; evento posterior válido sigue procesándose |
| 7 | Configuración de tópicos | 12% | `infra/kafka/init-topics.sh` | Dos tópicos 3/3, min ISR 2, retención siete días vs compactación por clave |
| 8 | Consumer groups | 12% | Analítica y auditoría independientes, concurrencia 3 | Miembros, asignación de particiones, offsets y lag; reequilibrio ante reinicio |
| 9 | Operación replicable de tópicos y grupos | 6% | API, init idempotente, `inspect.ps1`, reset controlado de grupo demo | Ejecutar operaciones y guardar su salida, no solo capturas del código |
| | **Total** | **100%** | | |

## Requisitos generales adicionales

- Java Spring Boot en microservicios y frontend Angular modular: conservar el banco y añadir analítica/administración.
- Backend y frontend deben compilar; pruebas de regresión previas y nuevas deben aprobar.
- Base cloud: se conserva configuración PostgreSQL por variables y se agrega SQL `002-streaming.sql`; una prueba local no acredita RDS activo.
- JWT y login OIDC/PKCE: mantener flujo existente; comprobar 401 sin token, 403 con CLIENTE y acceso ADMIN.
- RabbitMQ: mantener productor, consumidor, DLQ y microservicio administrador; Compose nuevo con dos nodos.
- Kafka: Compose con ZooKeeper, brokers, tópicos e interfaz Kafka UI.
- `.gitignore`: excluir dependencias, compilados, secretos y logs privados; revisar ZIP antes de publicarlo.
- Entrega: dos enlaces de GitHub en AVA y copia al docente. Preparar los enlaces; no se envía correo ni se entrega en AVA automáticamente.

## Condiciones para cerrar la entrega

Consultar `ev3-verificacion.md` para distinguir qué fue ejecutado de lo pendiente. No declarar cumplimiento completo si faltan los enlaces GitHub o la validación cloud solicitada por el curso.

## Pendientes reservados para la presentación EP6

La presentación requiere evidencias de API Manager, validación JWT en gateway, tenant/usuarios, despliegue cloud, clúster RabbitMQ de dos nodos, tres colas con DLQ y exchanges direct/topic. Esta copia conserva el flujo RabbitMQ de comprobantes; completar/verificar las otras dos colas y el exchange topic antes de preparar la demostración final. No confundir la existencia de tres particiones Kafka con tres colas RabbitMQ.

La defensa debe explicar: 3 ZooKeeper + 3 brokers (10%), 3 particiones + 3 réplicas (10%), Kafka UI (5%), flujo completo (12%), contratos (6%), reacción a eventos (12%), administración (15%), métricas (15%) y casos de uso/configuración (15%). No se han preparado diapositivas en esta etapa.
