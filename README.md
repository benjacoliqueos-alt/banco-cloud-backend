# Banco Cloud: backend de la tercera evaluación

Microservicios Java 17 / Spring Boot con PostgreSQL, JWT, RabbitMQ y Kafka. Kafka agrega analítica de inscripciones, sincronización del catálogo y auditoría independiente; RabbitMQ conserva la generación de comprobantes.

| Módulo | Responsabilidad | Puerto local |
|---|---|---:|
| ms-usuarios | Registro y aprobación del acceso | 8082 |
| ms-beneficios | Catálogo y productor de snapshots | 8081 |
| ms-inscripciones | Inscripciones, dos outbox y comprobantes | 8083 |
| ms-mensajeria-admin | Administración RabbitMQ | 8085 |
| ms-analitica | Consumidores Kafka, proyecciones y auditoría | 8086 |
| ms-kafka-admin | AdminClient, tópicos, grupos, offsets y lag | 8087 |
| bff | API para Angular y validación JWT | 8084 |
| streaming-common | DTO, validación y outbox Kafka compartidos | Biblioteca |

## Comenzar

- [Ejecución local y pruebas](documentacion/ev3-ejecucion.md).
- [Matriz de los nueve criterios de la rúbrica](documentacion/ev3-rubrica.md).
- [Arquitectura, contratos y decisiones](documentacion/ev3-arquitectura.md).
- [Resultados y pendientes](documentacion/ev3-verificacion.md).

Desde esta carpeta: `mvn.cmd -B -ntp verify`. Consultar la guía antes de iniciar Docker. Las credenciales se generan localmente y nunca se versionan.

Repositorio frontend: https://github.com/benjacoliqueos-alt/banco-cloud-frontend

Los documentos de fases anteriores describen antecedentes. La documentación `ev3-*` corresponde a esta entrega. La existencia del código no acredita por sí sola que el despliegue cloud esté activo.
