# Verificación del encargo

## Resultados guardados del 16 de noviembre de 2026

- Backend: 174 pruebas aprobadas, cero fallos/errores y dos pruebas RabbitMQ optativas omitidas. Incluye contratos, idempotencia, descarte de snapshots antiguos, outbox, rollback y permisos de administrador.
- Angular: 13 pruebas aprobadas y compilación de producción correcta. Las pantallas nuevas se verificaron además desde navegador.
- Kafka real: tres brokers, tres ZooKeeper, dos tópicos de negocio con tres particiones y factor de replicación tres, ISR tres, y dos DLT técnicos.
- Flujo integrado: login OIDC/PKCE, restricción CLIENTE/ADMIN, inscripción persistida, comprobante generado por RabbitMQ y demanda actualizada por Kafka.
- Cambio de disponibilidad: el segundo tópico actualiza la proyección del catálogo.
- Administración desde Angular: crear, inspeccionar, cambiar retención, aumentar particiones y eliminar un tópico administrativo; rechazo de borrado de tópico de negocio.
- Grupos: analítica y auditoría independientes, asignaciones visibles, seis particiones supervisadas por grupo y lag cero al completar el procesamiento.
- RabbitMQ: comprobados ambos nodos en `running_nodes` tras resolver el arranque inicial. Se conserva el flujo de comprobantes.
- Capturas locales de analítica y administración Kafka en escritorio y ancho 390 px, sin desbordamiento horizontal en las comprobaciones automatizadas.

## Verificación adicional del 29 de noviembre de 2026

- `streaming-flow.mjs`: recorrido completo aprobado, incluidos Kafka UI, permisos, ambos tópicos, comprobante RabbitMQ, CRUD administrativo, grupos y pantallas de escritorio/móvil.
- `npm run build`: compilación de producción aprobada con los últimos cambios.
- `resilience-flow.mjs`: reentrega de un evento real sin duplicar inscripciones; JSON roto y versión desconocida enviados a DLT por ambos grupos; consumo del evento válido posterior; producción y consumo con un broker y un ZooKeeper detenidos, ISR=2; reincorporación del broker con ISR=3 en las tres particiones del catálogo.
- `rebalance-flow.mjs`: segunda instancia real de ms-analitica con concurrencia 1; el grupo pasó de seis a ocho miembros, asignó particiones a la instancia nueva y procesó otro evento. Al detenerla, los seis miembros originales recuperaron las seis particiones sin asignaciones duplicadas y con lag cero.
- El primer intento de recuperación reveló un registro efímero todavía activo en ZooKeeper (`NodeExistsException`). Se agregó `restart: on-failure` y un margen de apagado de 60 segundos a los brokers; la prueba completa volvió a ejecutarse y aprobó. No se borraron datos ni registros de ZooKeeper.
- RabbitMQ volvió a iniciar con ambos nodos saludables tras corregir la dependencia de arranque del segundo nodo. La pertenencia al clúster se había comprobado previamente.
- Capturas revisadas de analítica en escritorio y Kafka en móvil; Kafka UI también comprobado por navegador. Los resultados detallados permanecen bajo `frontend/tmp/evidencias-resiliencia/` y las capturas bajo `frontend/tmp/evidencias-streaming/`.

## Pendientes para cerrar la entrega

1. Verificar base cloud, gateway, despliegue e integración con el laboratorio actual. Las pruebas PostgreSQL locales no acreditan RDS. La sesión AWS consultada el 29 de noviembre estaba vencida; el estudiante decidió dejar la nube pendiente por ahora.
2. Antes de la presentación: completar las tres colas RabbitMQ con sus DLQ y exchange topic requeridos en EP6; preparar después las diapositivas y el guion.

La rama de trabajo para ambos repositorios es `evaluacion-3-kafka`. Usar sus enlaces mientras no esté integrada en `main`. El resumen numérico de resiliencia y reequilibrio está en `ev3-evidencias-locales.json`.

Los resultados completos y los secretos locales están excluidos de Git; los scripts de prueba sí se versionan. Publicar únicamente evidencias revisadas, sin tokens ni credenciales. Esta lista refleja pruebas observadas; no representa una nota garantizada ni cumplimiento cloud completo.
