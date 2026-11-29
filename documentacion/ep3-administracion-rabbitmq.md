# Administracion de mensajeria (EP3)

## Implementacion local

Nuevo microservicio `ms-mensajeria-admin`, puerto 8085 y escucha local por defecto.
El BFF (8084) expone las mismas rutas y propaga el token del usuario. El microservicio
valida JWT y exige el scope `banco-cloud-access` y rol `ADMIN` del cliente
`banco-cloud-api`. Las credenciales de RabbitMQ son exclusivamente del servidor;
no se envian al navegador.

`RabbitAdminController` recibe solicitudes, los DTO validan entradas y
`RabbitAdminService` ejecuta las operaciones contra la API HTTP de administracion
de RabbitMQ. No se confunde este servicio con los productores/consumidores AMQP
del modulo de inscripciones.

## Rutas

Todas llevan el prefijo `/api/mensajeria`.

| Metodo | Ruta | Funcion |
| --- | --- | --- |
| GET | /queues | Listar colas administrables |
| POST | /queues | Crear cola durable |
| DELETE | /queues/{name} | Eliminar solo si esta vacia y sin consumidores |
| GET | /exchanges | Listar exchanges administrables |
| POST | /exchanges | Crear exchange durable direct, topic o fanout |
| DELETE | /exchanges/{name} | Eliminar solo si no esta en uso |
| GET | /bindings?exchange=...&queue=... | Listar enlaces entre ambos recursos |
| POST | /bindings | Crear enlace |
| DELETE | /bindings?exchange=...&queue=...&routingKey=... | Eliminar enlace |

Cuerpos JSON de ejemplo:

```json
{"name":"banco.admin.demo.queue","maxLength":100}
```

```json
{"name":"banco.admin.demo.exchange","type":"topic"}
```

```json
{"exchange":"banco.admin.demo.exchange","queue":"banco.admin.demo.queue","routingKey":"evento.#"}
```

Codificar los parametros de URL, especialmente `#` como `%23`. Fanout exige
routingKey vacia. Se usa el `properties_key` devuelto por RabbitMQ para eliminar
el binding, no se asume que sea igual a la routing key.

## Protecciones y decisiones

- Solo nombres `banco.admin.*` con caracteres alfanumericos, punto, guion y guion bajo.
  No permite administrar las colas del flujo de comprobantes ni sus DLQ.
- Limite de cola obligatorio entre 1 y 100000; overflow reject-publish.
- Colas administrables de tipo **classic durable**. La prueba con RabbitMQ local
  detecto que las quorum de esta version no admiten `if-unused` al borrar. No se
  elimina esa proteccion: las colas de demostracion usan classic. Las colas de
  inscripciones y DLQ siguen siendo quorum. No se afirma alta disponibilidad.
- DELETE protegido mediante condiciones evaluadas por el broker, no mediante
  leer primero el contador y luego borrar sin condiciones.
- API sin endpoint de purga, sin borrado forzado, sin creacion de usuarios ni vhosts.
- Sin reintentos automaticos ni redirecciones HTTP para las operaciones administrativas.
- Errores del broker se traducen a mensajes genericos, sin exponer credenciales.
- 401 sin token; 403 sin rol/scope; 400 entrada invalida; 404 recurso inexistente;
  409 configuracion incompatible o borrado rechazado; 502/503 fallo del broker.

## Configuracion para arrancar

Variables del microservicio: `RABBITMQ_ADMIN_USERNAME`, `RABBITMQ_ADMIN_PASSWORD`,
`RABBITMQ_MANAGEMENT_URL` (por defecto http://127.0.0.1:15674), `RABBITMQ_VHOST`
(banco-cloud), `KEYCLOAK_ISSUER`, `KEYCLOAK_JWKS`. Las credenciales son obligatorias.
El BFF acepta `MENSAJERIA_URL` (por defecto http://localhost:8085).

Las pruebas locales usan la cuenta del broker de desarrollo. Antes de AWS se debe
crear una cuenta administrativa de alcance limitado al vhost/recursos necesarios,
conservar los puertos de gestion privados y configurar TLS si cruza redes no confiables.
No publicar `.env`, tokens ni claves en GitHub.

## Verificacion reproducible

Desde la carpeta backend, con Docker y el broker local activos:

```powershell
mvn -B -ntp test
powershell -NoProfile -ExecutionPolicy Bypass -File infra/mensajeria/test-rabbit-admin.ps1
```

La prueba real crea recursos de nombre aleatorio, enlaza un topic con `evento.#`,
publica un mensaje, comprueba que no se pueda borrar la cola ocupada, consume el
mensaje de prueba, elimina binding, cola y exchange. Su limpieza solo afecta a
esos recursos efimeros. El script carga credenciales del `.env` local sin imprimirlas
y restaura las variables anteriores al terminar.

Las pruebas de autorizacion del nuevo microservicio usan autenticacion simulada;
las pruebas del BFF usan JWT firmados con una clave de prueba. No sustituyen una
prueba de inicio de sesion real en Keycloak.

## Pendiente

Interfaz Angular de administracion, integracion visual de comprobantes, recorrido
con login real, PostgreSQL, restauracion de identidad y despliegue en AWS. Este
avance no significa que toda la evaluacion este terminada.

Referencia de la API del broker: https://www.rabbitmq.com/docs/http-api-reference
