# spabila — Tu espacio, tu momento.

Plataforma de reserva de espacios compartidos. MVP single-tenant. Ver el plan en `Spabila__Plan_funcional_y_arquitectonico_v1.8.md` y el alcance acotado del MVP más abajo.

## Estructura

- `backend/`: monolito modular Maven con arquitectura hexagonal, un módulo por pieza:
  - `domain`: Java puro. Modelo, reglas, casos de uso (`port/in`, una operación `execute` cada uno) y puertos de salida (`*Port`).
  - `application`: un servicio por caso de uso (una sola responsabilidad), sin Spring.
  - Adaptadores de entrada: `api-rest` (controladores, seguridad web).
  - Adaptadores de salida: `persistence-postgres` (JPA, `*Adapter`), `password-bcrypt`, `mail-smtp` (correo por SMTP con invitaciones `.ics`), `captcha-turnstile` (captcha del registro con Cloudflare Turnstile).
  - `bootstrap`: arranque Spring Boot y cableado de los casos de uso con sus adaptadores.
- `frontend/`: React + TypeScript + Vite + Tailwind CSS 4 + `lucide-react`, mobile-first (navegación inferior en móvil, superior en escritorio). Arquitectura hexagonal como el backend (`domain`, `application`, `adapters`, `bootstrap`); kit de UI en `frontend/src/adapters/in/ui/kit/`, estilos en `frontend/src/index.css`.
- `deployment/`: `schema.sql`, Dockerfiles, Caddy y Compose.
- `spabila.sh`: instala, arranca y para el entorno (desarrollo y producción); ver «Script de desarrollo» y «Producción».
- `docs/`: documentación de diseño (`plan-notificaciones.md`: avisos por correo e invitaciones `.ics`).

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

Una base ya creada antes de la contraseña temporal y los cierres recurrentes necesita dos columnas y una tabla:
`ALTER TABLE app_user ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT FALSE; ALTER TABLE app_user ADD COLUMN IF NOT EXISTS credentials_reset_at TIMESTAMPTZ;`
y `CREATE TABLE location_recurring_closure (...)` con su índice `recurring_closure_location_idx`, tal como están en `deployment/db/schema.sql`.
Sin ellas el backend no arranca (`Schema-validation: missing column`).

Los avisos por correo se ven en desarrollo con Mailpit (`compose.dev.yaml`, bandeja en http://localhost:8025). Arranca el backend con
`SPABILA_MAIL_HOST=localhost SPABILA_MAIL_PORT=1025 SPABILA_MAIL_FROM=spabila@localhost SPABILA_PUBLIC_URL=http://localhost:5173`.

Los centros y espacios reales se cargan con `deployment/db/seed.sql` (Templo nuevo y Antigua parroquia, 11 espacios). El aforo es provisional (10) hasta que haya panel de administración.

## Script de desarrollo (`spabila.sh`)

Una sola orden instala y arranca el entorno de desarrollo: PostgreSQL y Mailpit en contenedores, el backend (jar) y el frontend (Vite).
Requisitos: Docker con Compose v2 **o Podman** con Compose (`podman compose`, que usa `docker-compose` o `podman-compose`), JDK 17 o superior, Maven y Node.js con npm. El script los comprueba.

```bash
./spabila.sh setup --start     # primera vez: instala, compila y arranca todo
./spabila.sh start             # día a día
./spabila.sh stop              # parar todo
```

Al terminar, la web está en http://localhost:5173, la API en :8080 y los correos de prueba en http://localhost:8025.
Acceso inicial: `admin@test.local` / `Dev-Spabila-2026!` (solo desarrollo).

| Comando | Qué hace | Opciones |
|---|---|---|
| `setup` | Comprueba requisitos, descarga las imágenes de Docker, hace `npm install`, compila el backend y arranca la base de datos | `--skip-tests` compila sin tests; `--start` arranca todo al terminar |
| `build` | Recompila el jar del backend y el frontend | `--skip-tests` |
| `start` | Arranca Docker (PostgreSQL y Mailpit), backend y frontend, y muestra el estado | `--no-frontend`, `--no-backend`, `--no-mail` (sin Mailpit), `--lan` (el frontend acepta otros PCs de la red: `http://IP-del-servidor:5173`) |
| `stop` | Para backend, frontend y Docker; la base de datos conserva sus datos | `--apps` solo backend y frontend; `--down` elimina también los contenedores (datos intactos) |
| `restart` | `stop` y `start` | las de `start` |
| `status` | Muestra qué está en marcha y las direcciones | |
| `logs [parte]` | Sigue los registros de `backend` (por defecto), `frontend`, `db` o `mailpit` | |
| `reset` | **Borra** la base de datos, la recrea con el esquema y los datos iniciales y rearranca | `-y`, `--yes` sin pedir confirmación |
| `test` | Tests del backend (sin empaquetar, no pisa el jar en marcha) y lint, tests y build del frontend | |
| `help` | Muestra la ayuda | |

Variables de entorno opcionales (se ponen delante del comando): `SPABILA_ADMIN_EMAIL`, `SPABILA_ADMIN_PASSWORD`, `SPABILA_BACKEND_PORT` (8080),
`SPABILA_FRONTEND_PORT` (5173) y las de correo (`SPABILA_MAIL_HOST`, `_PORT`, `_USER`, `_PASSWORD`, `_FROM`, `_STARTTLS`, `SPABILA_PUBLIC_URL`).
Si defines `SPABILA_MAIL_HOST` se usa ese SMTP en lugar de Mailpit, por ejemplo:

```bash
SPABILA_MAIL_HOST=smtp.gmail.com SPABILA_MAIL_PORT=587 SPABILA_MAIL_USER=yo@gmail.com \
  SPABILA_MAIL_PASSWORD=clave SPABILA_MAIL_FROM=yo@gmail.com ./spabila.sh restart --no-mail
```

Por defecto el frontend solo es accesible desde el propio PC; `start --lan` lo abre a la red (el acceso inicial de desarrollo es débil: úsalo solo en una red de confianza y abre el puerto 5173 en el cortafuegos si lo hay).
Los registros y los PID quedan en `.run/` (ignorado por git). Si algún puerto (8080, 5173, 5432, 1025, 8025) ya está en uso, el script avisa y no arranca.
Recompilar con `build` mientras el backend corre no lo para: usa `restart` para cargar el jar nuevo. El script es solo para desarrollo; la producción usa `deployment/compose.yaml`.

## Podman en lugar de Docker

El script usa Docker si está instalado y, si no, Podman; se fuerza con `SPABILA_ENGINE`:

```bash
SPABILA_ENGINE=podman ./spabila.sh setup --start
SPABILA_ENGINE=podman ./spabila.sh prod install --domain reservas.miiglesia.org
```

Los ficheros Compose y Dockerfiles valen para los dos (imágenes con nombre completo `docker.io/...`, montajes con `z` para SELinux). Notas para Podman sin root:
- Puertos 80/443 de producción: `sudo sysctl -w net.ipv4.ip_unprivileged_port_start=80` (y persistirlo en `/etc/sysctl.d/`).
- Para que `restart: unless-stopped` funcione tras reiniciar: `systemctl --user enable --now podman-restart.service` (y `loginctl enable-linger $USER` para que sigan sin sesión abierta).
- Comprobar que responde: `systemctl --user enable --now podman.socket`.

## Windows (WSL2)

`spabila.sh` es Bash y usa utilidades de Linux (`setsid`, `ss`, `/proc`…): **no funciona en PowerShell ni en Git Bash**. En Windows se ejecuta dentro de WSL2, y la forma recomendada es que **todo viva en la misma distro de WSL2** (script, JDK, Maven, Node y Podman):

1. En PowerShell como administrador: `wsl --install -d Ubuntu` y reiniciar. Pide usuario y contraseña de Linux.
2. Activar systemd en la distro (necesario para Podman sin root, `podman.socket` y el reinicio automático). En Ubuntu, `/etc/wsl.conf`:
   ```ini
   [boot]
   systemd=true
   ```
   y en PowerShell `wsl --shutdown`; después volver a abrir Ubuntu.
3. Dentro de Ubuntu instalar los requisitos:
   ```bash
   sudo apt update
   sudo apt install -y podman docker-compose openjdk-17-jdk maven git curl
   curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash - && sudo apt install -y nodejs
   ```
4. Clonar **dentro** del sistema de ficheros de Linux (`~/spabila-app`), nunca en `/mnt/c/...`: allí es muy lento y rompe permisos y finales de línea.
5. Arrancar con Podman:
   ```bash
   cd ~/spabila-app
   SPABILA_ENGINE=podman ./spabila.sh setup --start
   ```
6. Abrir en el navegador de Windows `http://localhost:5173`: WSL2 reenvía `localhost` a Windows. Mailpit: `http://localhost:8025`.

Notas:
- **Máquina de Podman (Podman Desktop / `podman machine`):** en Windows crea su propia distro WSL2 (`podman-machine-default`), gestionada por Podman y sin JDK, Maven ni Node. No hace falta para este flujo: instalar Podman dentro de la distro Ubuntu (paso 3) la sustituye, y `spabila.sh` y los contenedores quedan en la misma máquina. Si ya usas Podman Desktop, puedes dejarlo; son independientes.
- Si ya usas **Docker Desktop**, activa *Settings → Resources → WSL integration* para tu distro y el script lo detecta (`docker`) sin `SPABILA_ENGINE`.
- WSL2 se suspende si no hay ningún terminal abierto ni procesos en marcha: sirve para desarrollo y pruebas, no como servidor de producción. Para producción, un servidor Linux.
- Si publicas 80/443 (producción de prueba), ver las notas de Podman sin root de arriba. Para que otros PCs accedan a WSL2 hay que reenviar puertos con `netsh interface portproxy` o usar `networkingMode=mirrored` en `%UserProfile%\.wslconfig`.

## Producción

Con el script (todo en contenedores: PostgreSQL, backend, Caddy con HTTPS y copias de seguridad):

```bash
./spabila.sh prod install --domain reservas.miiglesia.org --admin-email admin@miiglesia.org
```

`prod install` crea `deployment/.env` si no existe (genera la contraseña de la base de datos y la del administrador, con permisos 600, y muestra la del
administrador una sola vez) y levanta todo. El `.env` no se versiona: guárdalo en un sitio seguro.

| Subcomando | Qué hace | Opciones |
|---|---|---|
| `prod install` | Crea el `.env` si falta y arranca todo | `--domain` (por defecto `localhost`), `--admin-email`, `--public-url`, `--mail-host`, `--mail-from`, `--mail-port`, `--mail-user`, `--mail-password`, `--force` (recrea el `.env`, guardando `.env.bak`), `-y` (sin preguntas) |
| `prod init` | Solo crea el `.env` | las mismas que `install` |
| `prod up` | Arranca y reconstruye las imágenes | `--no-build` |
| `prod stop` | Para (los datos se conservan) | |
| `prod down` | Elimina los contenedores; **nunca** borra volúmenes ni datos | |
| `prod restart` | `stop` y `up` sin reconstruir | |
| `prod status` | Estado de los servicios | |
| `prod logs [servicio]` | Registros de `db`, `backend` (por defecto), `web` o `backup` | |
| `prod update` | `git pull --ff-only` y `up` reconstruyendo | |
| `prod backup` | Copia de la base de datos ahora, en `deployment/backups/` | |

Otro fichero de entorno: `SPABILA_ENV_FILE=/ruta/.env ./spabila.sh prod ...`. Sin `--mail-host` y `--mail-from` no se envía ningún correo (se pueden añadir
después al `.env` y ejecutar `prod restart`). Para entrar desde otros PCs de la red, usa la IP o el nombre del servidor como `--domain`; con una IP o un
nombre local Caddy usa su propia CA y los navegadores avisarán del certificado hasta que se instale; con un dominio real obtiene un certificado de Let's Encrypt
(los puertos 80 y 443 deben ser accesibles). Este despliegue con Caddy y HTTPS todavía no se ha probado de punta a punta.

Sin el script, a mano:

```bash
cp deployment/.env.example deployment/.env   # y edita los valores
docker compose -f deployment/compose.yaml --env-file deployment/.env up -d --build
```

Correo (opcional): `SPABILA_MAIL_HOST`, `_PORT`, `_USER`, `_PASSWORD`, `_FROM`, `_STARTTLS` y `SPABILA_PUBLIC_URL`. Sin host y remitente no se envía nada;
los avisos quedan en la tabla `notification_outbox` y se reintentan. Los enviados se borran a los 14 días.

La base de datos no publica puertos. Caddy obtiene HTTPS automáticamente cuando `SPABILA_DOMAIN` es un dominio público.

### Con Cloudflare Tunnel (sin abrir puertos en el router)

Para un servidor en casa o en la parroquia, sin IP pública fija ni reenvío de puertos: el servicio `cloudflared` abre un túnel saliente hacia Cloudflare, que
pone el dominio y el HTTPS. Caddy sirve HTTP interno y no ocupa los puertos 80/443 del servidor (Docker le asigna otros libres, solo en `127.0.0.1`), así que
convive con otras aplicaciones de la misma máquina.

1. Un dominio gestionado en Cloudflare. En *Zero Trust → Redes → Túneles* crea un túnel «Cloudflared» y copia su token (no lo subas a git).
2. En el túnel, *Public Hostname*: `reservas.tudominio.org` con servicio `http://web:80`.
3. Instala con el token:

```bash
./spabila.sh prod install --domain reservas.tudominio.org --admin-email admin@tudominio.org --tunnel-token <TOKEN>
```

Esto escribe en el `.env` `SPABILA_DOMAIN='http://reservas.tudominio.org'` (el esquema `http://` evita que Caddy pida certificados), `SPABILA_BIND_ADDR`,
`SPABILA_TUNNEL_TOKEN` y activa el perfil `tunnel` de Compose. Sin script: `docker compose -f deployment/compose.yaml --env-file deployment/.env --profile tunnel up -d --build`.
El `Caddyfile` confía en las cabeceras `X-Forwarded-*` del túnel para que las cookies `Secure` y el CSRF vean `https`. Cloudflare descifra el tráfico en su borde:
si lo usas, menciónalo en la política de privacidad (`Privacy.tsx`). Este modo todavía no se ha probado de punta a punta.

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
contraste suficiente, sin scroll horizontal a 320 px y horas en pasos de 30 minutos. Se audita con axe-core en cada pantalla.

La portada pública (`frontend/src/adapters/in/ui/pages/Landing.tsx`) es una landing comercial con el lema «Tus espacios, mejor organizados.»: hero, problema/solución, funcionalidades, casos de uso ilustrativos, cómo funciona, preguntas frecuentes y cierre, con anclas en la cabecera. «Crear cuenta» abre el registro e «Iniciar sesión» el acceso; las personas con sesión no la ven. El título y la descripción para buscadores están en `frontend/index.html`.

`frontend/src/adapters/in/ui/pages/Privacy.tsx` contiene la política de privacidad (accesible sin sesión desde la portada y desde el acceso). Es un texto
genérico: la organización que despliegue el servicio debe revisarlo y, si procede, indicar su identidad y un contacto.

## Estado del MVP

Los cuatro hitos están hechos: reservas con validaciones de dominio y restricción de exclusión en PostgreSQL;
registro y aprobación de usuarios, con eliminación de cuentas (y sus reservas) y contraseña temporal con cambio obligatorio por el administrador; lugares, espacios, horarios y cierres con panel de administración; cancelar,
finalizar y ampliar reservas, "Mis reservas" (tabla paginada con histórico y filtros por estado, sala, fechas, serie y motivo) y calendario semanal como pantalla principal (por sitio, filtrable por sala, con cambio de semana, reserva pulsando un hueco libre y gestión desde el propio calendario; las de otras personas muestran el tramo, el nombre de quien reservó, el motivo, el color y el emoji, nunca su correo; cada reserva puede llevar un color de una paleta y un emoji opcional, con tooltip y detalle completo; el formulario solo ofrece horas dentro del horario del sitio, y lo abierto, cerrado y pasado se distinguen por color y rayado); vista de día con las salas en filas y las horas en columnas (elegir día y sala o todas); reservas recurrentes al estilo Outlook (cada N semanas, en uno o varios días de la semana, hasta una fecha o un número de reservas, de 2 a 52 en total, a la misma hora local del lugar, con vista previa de las fechas; todo o nada: si una fecha está ocupada o cae fuera de horario no se crea ninguna; se puede cancelar solo una ocurrencia o esa y las siguientes); modificar una reserva futura (otra sala, día u hora; en una serie solo cambia esa ocurrencia, y motivo, color y emoji pueden aplicarse a las siguientes); cierres puntuales (festivos, obras) y cierres semanales por franja horaria (hora de comida, solo fines de semana…) visibles en el calendario y sin horas ofrecidas en los formularios; perfil de usuario (nombre, teléfono, cargo, contraseña y foto, que solo ven su dueño y los administradores); política de contraseñas (10 caracteres como mínimo, con mayúscula, minúscula, número y carácter especial); avisos por correo (cuenta, contraseña, perfil y reservas, con aviso a los administradores de cada solicitud nueva) con invitación de calendario (`.ics`) que se actualiza y se cancela sola con la reserva; un correo por operación, aunque sea una serie; nombre y logo de la compañía del sitio, que sube el administrador y se ven junto al de spabila (también en la portada y el acceso); identidad visual oficial de spabila (logo, paleta azul profundo y turquesa) y portada pública; accesibilidad, privacidad y copias de seguridad.

Fuera del MVP: recurrencia diaria, mensual o anual y excepciones dentro de una serie, recordatorios y preferencias de notificación, informes, vista mensual, recuperación de contraseña por autoservicio y multi-tenant.
