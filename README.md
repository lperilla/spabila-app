# spabila — Tu espacio, tu momento.

Plataforma de reserva de espacios compartidos. MVP single-tenant. Ver el plan en `Spabila__Plan_funcional_y_arquitectonico_v1.8.md` y el alcance acotado del MVP más abajo.

## Estructura

- `backend/`: monolito modular Maven con arquitectura hexagonal, un módulo por pieza:
  - `domain`: Java puro. Modelo, reglas, casos de uso (`port/in`, una operación `execute` cada uno) y puertos de salida (`*Port`).
  - `application`: un servicio por caso de uso (una sola responsabilidad), sin Spring.
  - Adaptadores de entrada: `api-rest` (controladores, seguridad web).
  - Adaptadores de salida: `persistence-postgres` (JPA, `*Adapter`), `password-bcrypt`, `mail-smtp` (correo por SMTP con invitaciones `.ics`).
  - `bootstrap`: arranque Spring Boot y cableado de los casos de uso con sus adaptadores.
- `frontend/`: React + TypeScript + Vite + Tailwind CSS 4 + `lucide-react`, mobile-first (navegación inferior en móvil, superior en escritorio). Arquitectura hexagonal como el backend (`domain`, `application`, `adapters`, `bootstrap`); kit de UI en `frontend/src/adapters/in/ui/kit/`, estilos en `frontend/src/index.css`.
- `deployment/`: `schema.sql`, Dockerfiles, Caddy y Compose.

## Desarrollo local

```bash
docker compose -f deployment/compose.dev.yaml up -d      # PostgreSQL con el esquema
cd backend && mvn package                                  # compila y pasa los tests de dominio
SPABILA_ADMIN_EMAIL=admin@test.local SPABILA_ADMIN_PASSWORD='Local-Dev-2026!' \
  java -jar bootstrap/target/spabila.jar                   # API en :8080
cd ../frontend && npm install && npm run dev               # web en :5173 (proxy a /api)
```

Hace falta JDK 17 o superior (el proyecto compila con `release 17`).

El esquema (`deployment/db/schema.sql`) se aplica solo al crear la base de datos vacía. Para recrearla:
`docker compose -f deployment/compose.dev.yaml down -v`.

Una base ya creada antes de las reservas recurrentes necesita la columna nueva:
`ALTER TABLE booking ADD COLUMN series_id VARCHAR(36); CREATE INDEX booking_series_idx ON booking (series_id) WHERE series_id IS NOT NULL;`

Una base ya creada antes del perfil de usuario necesita las columnas y la tabla de la foto:
`ALTER TABLE app_user ADD COLUMN phone VARCHAR(30), ADD COLUMN job_title VARCHAR(100); CREATE TABLE user_photo (user_id BIGINT PRIMARY KEY REFERENCES app_user (id) ON DELETE CASCADE, content_type VARCHAR(30) NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp')), data BYTEA NOT NULL, updated_at TIMESTAMPTZ NOT NULL DEFAULT now());`

Una base ya creada antes del logo y el nombre del sitio necesita sus dos tablas:
`CREATE TABLE site (id SMALLINT PRIMARY KEY CHECK (id = 1), name VARCHAR(100)); CREATE TABLE site_logo (id SMALLINT PRIMARY KEY CHECK (id = 1), content_type VARCHAR(30) NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp')), data BYTEA NOT NULL, updated_at TIMESTAMPTZ NOT NULL DEFAULT now());`

Una base ya creada antes de las notificaciones necesita la bandeja de salida:
`CREATE TABLE notification_outbox (...)` y su índice, tal como están en `deployment/db/schema.sql`.

Los avisos por correo se ven en desarrollo con Mailpit (`compose.dev.yaml`, bandeja en http://localhost:8025). Arranca el backend con
`SPABILA_MAIL_HOST=localhost SPABILA_MAIL_PORT=1025 SPABILA_MAIL_FROM=spabila@localhost SPABILA_PUBLIC_URL=http://localhost:5173`.

Los centros y espacios reales se cargan con `deployment/db/seed.sql` (Templo nuevo y Antigua parroquia, 11 espacios). El aforo es provisional (10) hasta que haya panel de administración.

## Producción

```bash
cp deployment/.env.example deployment/.env   # y edita los valores
docker compose -f deployment/compose.yaml --env-file deployment/.env up -d --build
```

Correo (opcional): `SPABILA_MAIL_HOST`, `_PORT`, `_USER`, `_PASSWORD`, `_FROM`, `_STARTTLS` y `SPABILA_PUBLIC_URL`. Sin host y remitente no se envía nada;
los avisos quedan en la tabla `notification_outbox` y se reintentan. Los enviados se borran a los 14 días.

La base de datos no publica puertos. Caddy obtiene HTTPS automáticamente cuando `SPABILA_DOMAIN` es un dominio público.

## Copias de seguridad

En producción, el servicio `backup` de Compose hace una copia de PostgreSQL cada 24 h en `deployment/backups/`
(`SPABILA_BACKUP_DIR`) y borra las de más de 14 días (`SPABILA_BACKUP_KEEP_DAYS`; la política de privacidad dice 14).
**Guarda también copias fuera del servidor**: una copia en el mismo disco no protege de perder el disco.

Restaurar en una base nueva (`spabila_restore`, sin tocar la real) y comprobarla:

```bash
docker compose -f deployment/compose.yaml --env-file deployment/.env run --rm --no-deps \
  -e PGDATABASE=postgres --entrypoint sh backup /scripts/restore.sh /backups/spabila-FECHA.dump
```

El script muestra el recuento de filas por tabla y comprueba que existe la restricción `booking_no_overlap`.
Para sustituir la base real: parar el backend y añadir `-e CONFIRM_OVERWRITE=yes` y la base `spabila` como segundo
argumento. Una copia puntual a mano: `docker compose -f deployment/compose.yaml --env-file deployment/.env run --rm --no-deps backup once`.

Probado: copia → restauración en base limpia → mismas filas, restricción de solapes activa y backend arrancando
contra la base restaurada. Conviene repetir la prueba de restauración de vez en cuando.

## Accesibilidad y privacidad

La interfaz cumple lo básico de WCAG 2.1 AA: etiquetas en todos los campos, foco visible, enlace "Saltar al contenido",
pestañas operables con flechas, foco y título de página al cambiar de pantalla, mensajes con `role="alert"/"status"`,
contraste suficiente, sin scroll horizontal a 320 px y horas en pasos de 15 minutos. Se audita con axe-core en cada pantalla.

`frontend/src/adapters/in/ui/pages/Privacy.tsx` contiene la política de privacidad (accesible sin sesión desde la portada y desde el acceso). Es un texto
genérico: la organización que despliegue el servicio debe revisarlo y, si procede, indicar su identidad y un contacto.

## Estado del MVP

Los cuatro hitos están hechos: reservas con validaciones de dominio y restricción de exclusión en PostgreSQL;
registro y aprobación de usuarios; lugares, espacios, horarios y cierres con panel de administración; cancelar,
finalizar y ampliar reservas, "Mis reservas" (tabla paginada con histórico y filtros por estado, sala, fechas, serie y motivo) y calendario semanal como pantalla principal (por sitio, filtrable por sala, con cambio de semana, reserva pulsando un hueco libre y gestión desde el propio calendario; las de otras personas muestran el tramo y el nombre de quien reservó, nunca su correo ni el motivo; el formulario solo ofrece horas dentro del horario del sitio, y lo abierto, cerrado y pasado se distinguen por color y rayado); vista de día con las salas en filas y las horas en columnas (elegir día y sala o todas); reservas recurrentes al estilo Outlook (cada N semanas, en uno o varios días de la semana, hasta una fecha o un número de reservas, de 2 a 52 en total, a la misma hora local del lugar, con vista previa de las fechas; todo o nada: si una fecha está ocupada o cae fuera de horario no se crea ninguna; se puede cancelar solo una ocurrencia o esa y las siguientes); modificar una reserva futura (otra sala, día u hora; en una serie solo cambia esa ocurrencia); cierres puntuales (festivos, obras) visibles en el calendario y sin horas ofrecidas en los formularios; perfil de usuario (nombre, teléfono, cargo, contraseña y foto, que solo ven su dueño y los administradores); política de contraseñas (10 caracteres como mínimo, con mayúscula, minúscula, número y carácter especial); avisos por correo con invitación de calendario (`.ics`) que se cancela sola al cancelar la reserva; nombre y logo de la compañía del sitio, que sube el administrador y se ven junto al de spabila (también en la portada y el acceso); identidad visual oficial de spabila (logo, paleta azul profundo y turquesa) y portada pública; accesibilidad, privacidad y copias de seguridad.

Fuera del MVP: recurrencia diaria, mensual o anual y excepciones dentro de una serie, recordatorios y preferencias de notificación, informes, vista mensual, recuperación de contraseña, borrado de cuentas desde la
interfaz y multi-tenant.
