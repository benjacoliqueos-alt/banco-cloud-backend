# Entorno local de la tercera evaluación

Guía vigente: [ejecución y pruebas](../../documentacion/ev3-ejecucion.md). Resultados: [verificación](../../documentacion/ev3-verificacion.md).

Este entorno contiene PostgreSQL y Keycloak en el proyecto `banco-cloud-ev5-local`. RabbitMQ y Kafka se ejecutan con sus propios archivos Compose, indicados en la guía. Las aplicaciones usan siete puertos, del 8081 al 8087; Angular usa 4200 y Kafka UI 8090.

`initialize.ps1` genera contraseñas aleatorias y las conserva si ya existen. Las cuentas ficticias del portal están en `secrets/cuentas-locales.json`; no publicar ese archivo ni `.env`. El login usa Authorization Code con PKCE y el backend valida JWT.

`001-base.sql` y `002-streaming.sql` se ejecutan al inicializar un volumen vacío. En una base existente hay que aplicar la migración aditiva correspondiente. `start-services.ps1` inicia únicamente los servicios cuyos puertos estén libres y acepta `-Only` para un módulo concreto. Confirmar disponibilidad en sus logs; tener PID no acredita un arranque correcto.

`stop-services.ps1` detiene los procesos Java de esta copia. Los comandos de detención y las pruebas completas están en la guía. Conservar los volúmenes para mantener los datos.
