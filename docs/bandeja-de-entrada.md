# Bandeja de entrada del administrador (issue #37)

Responsable: Diego Saavedra · rama `feature/diego`.

## Qué hace

- El formulario **Contacto** de la tienda guarda cada mensaje en la tabla `mensajes_contacto` (nombre, correo, asunto, mensaje, fecha y si ya se leyó).
- El formulario **Reserva tu mesa** guarda cada solicitud en la tabla `reservas` con el estado *Pendiente de confirmación*.
- El administrador revisa las dos cosas en una vista nueva, **`/admin/bandeja`**, con dos pestañas:
  - **Mensajes de contacto**: los nuevos salen marcados como «Nuevo». Se pueden marcar como leídos o no leídos, responder por correo (abre el correo con el asunto «Re: …») y eliminar (pide confirmación antes).
  - **Reservas de mesa**: nombre, teléfono (con enlace para llamar y a WhatsApp), día y hora, personas y comentario. Después de llamar al cliente, el estado se cambia a *Confirmada* o *Cancelada*.
  - Cada pestaña tiene un filtro (*Sin leer* / *Por confirmar*) y un contador de pendientes.
- En **Pedidos recibidos** (`/admin/pedidos`) hay un botón **Bandeja de entrada** con un contador rojo de lo que falta revisar (mensajes sin leer + reservas por confirmar).

## Cómo probarlo

1. Levantar la aplicación (Docker Compose o Kubernetes, ver `docs/entrega-final.md`).
2. En la tienda, enviar un mensaje desde **Contacto** y una solicitud desde **Reserva tu mesa**.
3. Entrar como administrador (**Admin** en el menú). En *Pedidos recibidos* aparece el contador; el botón **Bandeja de entrada** abre la vista nueva.

## API (solo con sesión de administrador; sin sesión responde 401)

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/api/admin/bandeja/resumen` | `{ "mensajesNoLeidos": n, "reservasPendientes": n }` |
| GET | `/api/admin/bandeja/mensajes` | Mensajes de contacto, del más reciente al más antiguo |
| PATCH | `/api/admin/bandeja/mensajes/{id}` | Marcar como leído o no leído: `{ "leido": true }` |
| DELETE | `/api/admin/bandeja/mensajes/{id}` | Eliminar un mensaje |
| GET | `/api/admin/bandeja/reservas` | Solicitudes de reserva, de la más reciente a la más antigua |
| PATCH | `/api/admin/bandeja/reservas/{id}` | Cambiar el estado: `Pendiente de confirmación`, `Confirmada` o `Cancelada` |

Los formularios públicos siguen usando `POST /api/contacto` y `POST /api/reservas`.

## Base de datos

Se agregó la columna `leido` a `mensajes_contacto` (`boolean default false`). JPA (`ddl-auto=update`) la crea sola al arrancar y los mensajes que ya existían quedan como no leídos; no hay que tocar MySQL a mano. La tabla `reservas` no cambió.

## Para el dashboard (#35)

El dashboard puede enlazar a `/admin/bandeja` (o directo a la pestaña de reservas con `/admin/bandeja#reservas`) y usar `/api/admin/bandeja/resumen` para mostrar los indicadores de mensajes y reservas pendientes.

## Archivos

- Backend: `BandejaAdminController`, `BandejaViewController`, `ReservaService` y `BandejaDtos` (nuevos); cambios en `MensajeContacto`, `MensajeContactoService`, `MensajeContactoRepository` y `ReservaRepository`.
- Vista: `templates/admin-bandeja.html`, `static/css/admin-bandeja.css` y `static/js/admin-bandeja.js` (nuevos); botón nuevo en `templates/admin-pedidos.html`.
- Prueba automática: `src/test/java/com/gestionhoteles/backend/BandejaAdminTest.java`. Usa H2 en memoria, así que no necesita MySQL; corre con `mvn test` y en el workflow `ci.yml` (`mvn -B package`).
