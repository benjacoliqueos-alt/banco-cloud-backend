# EP3: comprobantes asincronos de inscripcion

## Que se implementa en esta etapa

Una nueva inscripcion guarda un evento pendiente en `inscripcion_outbox` dentro de la misma transaccion. Un publicador programado envia ese evento a RabbitMQ; un consumidor genera un comprobante persistente con folio y fecha. Se consulta en `GET /api/inscripciones/{id}/comprobante`, tanto en el microservicio como a traves del BFF.

Es un comprobante estructurado JSON, no un PDF, correo enviado ni documento firmado. La vista Angular y el microservicio administrador de RabbitMQ son etapas pendientes.

## Garantias y limites

1. La inscripcion y su evento se guardan juntos o se revierten juntos. La solicitud no espera a RabbitMQ.
2. El publicador marca el evento enviado solo al recibir publisher confirm positivo y sin retorno por ausencia de ruta. Si no hay conexion, conserva el pendiente y lo intentara en otro ciclo.
3. Una caida entre la confirmacion del broker y el commit de outbox puede producir reentregas. El consumidor es idempotente: bloqueo de la inscripcion y clave primaria por inscripcion impiden generar otro comprobante.
4. El consumidor realiza ACK manual despues del commit del comprobante. Si falla el ACK, deja que el cierre del canal provoque la reentrega; no envia un segundo rechazo sobre esa entrega.
5. Errores transitorios de acceso a datos tienen tres intentos por entrega, separados por 250 ms de forma predeterminada. Errores permanentes o JSON invalido no se reintentan.
6. Tras fallar, se usa NACK sin requeue y RabbitMQ deriva el mensaje al DLX/DLQ. La cola origen quorum usa dead lettering at-least-once y overflow reject-publish. Una caida del consumidor puede reiniciar el contador de intentos en una nueva entrega; no se promete procesamiento exactly-once.
7. El entorno local es de un solo nodo, sin alta disponibilidad. Los volumenes no sustituyen un respaldo.

## Configuracion centralizada

Los nombres estan en `MessagingProperties`, sobreescribibles con propiedades `banco.messaging.*`. Los beans Queue, Exchange y Binding estan en `MessagingConfiguration`. El servicio de negocio no conoce nombres ni conexiones de RabbitMQ.

| Recurso | Valor predeterminado |
|---|---|
| Exchange | banco.inscripciones.v1 |
| Routing key | inscripcion.creada.v1 |
| Cola | banco.inscripciones.comprobantes.v1 |
| Dead-letter exchange | banco.inscripciones.dlx.v1 |
| Dead-letter routing key | comprobante.fallido.v1 |
| DLQ | banco.inscripciones.comprobantes.dlq.v1 |

El contrato version 1 contiene solo `version` e `inscripcionId`. Nunca incluye tokens ni contrasenas. Los logs identifican el evento o delivery tag y la clase del error; no registran el cuerpo arbitrario de mensajes rechazados.

## Ejecucion y pruebas

Desde el backend:

```powershell
mvn -B -ntp test
./infra/mensajeria/test-rabbit-flow.ps1
```

La primera orden ejecuta pruebas sin necesitar un broker. La segunda requiere RabbitMQ de `compose.local.yaml` saludable; carga las credenciales desde `.env` sin imprimirlas y usa colas/exchanges temporales con nombres aleatorios propios. Al terminar elimina solo esa topologia de prueba, no los recursos del banco.

La prueba real comprueba inscripcion, evento, confirmacion, comprobante, reentrega idempotente y un JSON invalido en DLQ con encabezado x-death. Usa H2 para persistencia y dobles para la autenticacion y servicios externos: no demuestra login real, RDS ni el despliegue AWS.

## Activacion en la aplicacion

Activar el perfil `messaging` y proporcionar RABBITMQ_USERNAME/RABBITMQ_PASSWORD por entorno. El puerto local es 5674, el virtual host banco-cloud. En una red Docker o AWS ajustar RABBITMQ_HOST y RABBITMQ_PORT a la conexion interna real. No utilizar la credencial administradora del laboratorio como credencial de aplicacion en el despliegue final.

Antes de activar contra PostgreSQL, aplicar `infra/mensajeria/001-comprobantes-postgresql.sql` en el esquema de Inscripciones y comprobarlo con ddl-auto=validate. No se ha aplicado esta migracion a AWS. Las inscripciones antiguas no se publican retroactivamente; este cambio crea eventos al registrar nuevas inscripciones.

Sin el perfil de mensajeria se guardan eventos pero no se publican ni se inicia el consumidor. El endpoint informa PENDIENTE hasta generar el comprobante. Un evento en DLQ tambien permanece pendiente de resolucion desde ese endpoint; un estado de fallo visible en la UI y reproceso autorizado quedan pendientes.

## Seguridad

El endpoint requiere scope banco-cloud-access, rol CLIENTE, usuario activo y propiedad de la inscripcion. Consultar el UUID de otro cliente responde 404. El BFF reenvia el token al microservicio sin eliminar esas verificaciones.

## Referencias tecnicas

- https://www.rabbitmq.com/docs/confirms
- https://www.rabbitmq.com/docs/quorum-queues
- https://docs.spring.io/spring-amqp/docs/current/api/org/springframework/amqp/rabbit/connection/CorrelationData.html
