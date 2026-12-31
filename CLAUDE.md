# CLAUDE.md: spabila-app

Contexto para Claude Code. Responde siempre en español. El código (clases, métodos, paquetes) va en inglés; comentarios y mensajes al usuario, en español.

## Qué es este proyecto

**spabila** (nombre oficial; en la marca va en minúsculas, en el texto corrido «Spabila»): plataforma de reserva de espacios compartidos. Lema: «Tu espacio, tu momento.» MVP single-tenant. Es un monolito modular con **arquitectura hexagonal** (backend) y una SPA (frontend). Plan funcional: `Spabila__Plan_funcional_y_arquitectonico_v1.8.md` (si está disponible) y `README.md`.

Reglas de negocio centrales (viven en el dominio, nunca en un adaptador):
- Las reservas no pueden solaparse en un mismo espacio. Además lo garantiza la restricción de exclusión `booking_no_overlap` de PostgreSQL: es la última línea de defensa, no sustituye a la regla de dominio.
- Solo se reserva dentro del horario del sitio y fuera de sus cierres.
- Los usuarios se registran y un administrador los aprueba; un usuario inactivo no puede operar.
- Las reservas de otras personas muestran el tramo, el nombre, el motivo y la personalización (color y emoji) a cualquier usuario con sesión, **nunca** el correo. El motivo avisa en el formulario de que lo verá todo el mundo. (El motivo en los correos de notificación sigue yendo solo al dueño.)
- **Roles** (`domain.user.model.Role`): `SUPER_ADMIN` (superadministrador), `ADMIN` (en la interfaz, «Gestor») y `USER` («Usuario»). El gestor administra sitio, lugares, salas, reservas y aprueba, rechaza o bloquea **usuarios**. Solo el superadministrador: «Seguridad» (intentos de acceso), identidad del sitio, eliminar cuentas, restablecer contraseñas y hacer o quitar gestores (`ChangeUserRole`, `POST /api/admin/users/{id}/role`; solo entre `ADMIN` y `USER`, sobre cuentas activas; nunca se crea otro superadministrador por la API). El rol `ADMIN` conserva su nombre en la API (compatibilidad). `Role.canManage` decide a quién se puede aprobar o bloquear (gestor: usuarios; superadministrador: usuarios y gestores; nunca a otro superadministrador ni a uno mismo, `ADMIN_PROTECTED` / `CANNOT_CHANGE_SELF`); `Role.isAdmin()` es «gestor o superadministrador» (usar esto en lugar de comparar con `ADMIN`). Lo impone `SecurityConfig` por URL **y** `ManagedUserGuard` en los casos de uso (`SUPER_ADMIN_REQUIRED`, 403). El rol se relee en cada petición (`UserAccess.role` en `ActiveUserFilter`): un cambio de rol surte efecto sin volver a entrar. El `AdminSeeder` crea el administrador inicial como `SUPER_ADMIN`. Frontend: `isAdmin`, `isSuperAdmin` y `canManage` en `domain/user/model.ts` (deben coincidir con `Role.java`); `Admin.tsx` solo muestra «Sitio» y «Seguridad» al superadministrador. Para bases ya creadas: `ALTER TABLE app_user ALTER COLUMN role TYPE VARCHAR(12); ALTER TABLE app_user DROP CONSTRAINT IF EXISTS app_user_role_check; ALTER TABLE app_user ADD CONSTRAINT app_user_role_check CHECK (role IN ('SUPER_ADMIN','ADMIN','USER')); UPDATE app_user SET role = 'SUPER_ADMIN' WHERE role = 'ADMIN';` (el último paso convierte en superadministradores a los administradores actuales).
- **Seguridad en la aplicación** («Administración → Seguridad», solo superadministrador; `GET` y `DELETE /api/admin/security/login-attempts`, casos de uso `SearchLoginAttempts` y `DeleteLoginAttempts`): lista **paginada en el servidor** de los correos con intentos fallidos, con filtros (`q` texto en el correo, `email` exacto, `lock` ALL/LOCKED/NOT_LOCKED, `minFailures`, `from`/`to` sobre el último fallo), orden (`sort` LAST_FAILURE/EMAIL/FAILURES/LOCKED_UNTIL y `dir`) y página (`page`, `size` hasta 100; criterios `LoginAttemptSearchCriteria`, `INVALID_SEARCH`). `DELETE` borra **todo lo que cumple los filtros** (sin paginar; con `email`, solo ese; sin filtros, todo) y levanta los bloqueos; responde `{deleted}`. La UI ofrece «Desbloquear/Borrar» por fila y «Borrar los N filtrados», con confirmación.
- **Bloqueo por intentos fallidos de acceso** (`AuthenticateUserService`; `domain.user.model.LoginAttempt`, puerto `LoginAttemptPort`, tabla `login_attempt`): 5 fallos seguidos del mismo correo (dentro de 15 minutos entre sí) bloquean el acceso 15 minutos. Se cuenta **por correo, exista o no la cuenta**, para que el bloqueo no delate qué cuentas hay, y una vez bloqueado se rechaza sin comprobar la contraseña (ni siquiera la correcta) ni gastar BCrypt. Un acceso correcto borra los fallos; los registros se purgan al día siguiente (`RETENTION`). Código `TOO_MANY_ATTEMPTS` → 429 con `Retry-After` (`TooManyAttemptsException`, traducida en `ApiExceptionHandler`); la UI muestra el mensaje del servidor. Contrapartida conocida: alguien puede bloquear el acceso de otra persona a propósito durante 15 minutos. No cubre `PUT /api/profile/password` ni el registro: para eso y para frenar por IP, reglas de limitación de velocidad en Cloudflare (la aplicación no ve la IP real). Para bases ya creadas hay que crear la tabla (ver `schema.sql`). Si cambia, actualizar `Privacy.tsx`.
- **Política de contraseñas** (`PasswordPolicy`, `domain.user.model`; la usan `RegisterUser` y `ChangePassword`): de 10 caracteres a 72 **bytes** UTF-8 (límite de bcrypt), con al menos una mayúscula, una minúscula, un número y un carácter especial (los espacios no cuentan); sin ser una contraseña común (lista corta, ignorando tildes, signos y cifras finales) ni contener el correo (parte local) o una palabra del nombre de 4 letras o más. Códigos de error (422): `PASSWORD_TOO_SHORT`, `PASSWORD_TOO_LONG`, `PASSWORD_WEAK`, `PASSWORD_TOO_COMMON`, `PASSWORD_CONTAINS_PERSONAL_DATA`. El frontend la replica en `domain/user/passwordPolicy.ts` (`checkPassword`, `passwordChecklist`) para validar el formulario y mostrar la lista de requisitos (`PasswordRequirements`): si cambia la regla o la lista de contraseñas comunes, cambiarla en `PasswordPolicy.java` **y** en `passwordPolicy.ts`. Solo se aplica al registrarse y al cambiarla: quien ya tenga una contraseña anterior sigue entrando. La contraseña del administrador inicial (`SPABILA_ADMIN_PASSWORD`, `AdminSeeder`) también la cumple: si no, el arranque falla con el motivo (solo cuando el administrador aún no existe).

Reservas recurrentes (series), al estilo del «Periódico» de Outlook:
- **Patrón semanal:** repetir cada N semanas, en uno o varios días de la semana (L M X J V S D), a la misma hora local del lugar.
- **Fin de la serie:** por fecha límite («hasta el…») o por número de repeticiones. Tope de 52 ocurrencias; mínimo 2.
- **Atómicas (todo o nada):** si alguna fecha está ocupada, cierra o cae fuera de horario, no se crea ninguna. Se unen por `series_id` en `booking`.
- Cada ocurrencia es una reserva normal que cumple todas las reglas y la restricción `booking_no_overlap`.
- Se puede cancelar una sola ocurrencia, o esa y las siguientes.
- El cálculo de las fechas de la serie es **lógica de dominio** (el patrón es un objeto valor inmutable, p. ej. `RecurrencePattern`), no del controlador ni de la UI. La UI solo recoge el patrón y puede mostrar una vista previa de las fechas, pero la autoridad es el backend.
- **Estado: implementado.** Backend: `RecurrencePattern` (`domain.booking.model`, record inmutable; sin días = el día de la primera reserva) y `POST /api/bookings/recurring` con `intervalWeeks`, `daysOfWeek`, y `occurrences` **o** `until` (uno de los dos). La petición antigua (solo `occurrences`) sigue funcionando. Las semanas van de lunes a domingo, la primera reserva es el primer día elegido que no sea anterior a la fecha de inicio y las series de menos de 2 o más de 52 reservas se rechazan con `INVALID_RECURRENCE`. Frontend: `domain/booking/recurrence.ts` calcula las mismas fechas para la vista previa, `useRecurrenceDraft` y `RecurrenceFields` son el formulario. Cubierto con tests de dominio (incluido el cambio de hora), de aplicación, de adaptador y e2e. Si cambia la regla de cálculo, cambiarla en `RecurrencePattern.java` **y** en `recurrence.ts`, que deben dar las mismas fechas.

**Color y emoji por reserva** (opcionales, atributos de la **reserva**, no del usuario ni de la sala): `booking.color` (VARCHAR 16) y `booking.emoji` (VARCHAR 32), ambos nulos en las reservas anteriores. `color` es un id de una **paleta cerrada** (`BookingColor`: rose, orange, amber, lime, emerald, teal, sky, indigo, violet, slate; `INVALID_COLOR`, 422) y nunca un valor CSS; `emoji` es un único carácter percibido (`BookingEmoji`: admite secuencias compuestas, sin letras ni espacios sueltos; `INVALID_EMOJI`, 422; Java 17 no segmenta ZWJ, por eso la comprobación es propia). Frontend: `domain/booking/bookingColor.ts` y `bookingEmoji.ts` (misma regla: si cambia la paleta o la validación, cambiarla en Java **y** en TypeScript). Los llevan `POST /api/bookings`, `POST /api/bookings/recurring` (todas las ocurrencias) y `PUT /api/bookings/{id}`; en el `PUT` ausente o `null` **quita** el valor, así que el formulario reenvía siempre los vigentes (finalizar, ampliar y cancelar los conservan). Se devuelven en el calendario (para todos), «Mis reservas» y las reservas próximas del administrador. Para bases ya creadas: `ALTER TABLE booking ADD COLUMN color VARCHAR(16), ADD COLUMN emoji VARCHAR(32);`. UI: `ColorPicker`, `EmojiPicker` y `CalendarEvent` (`adapters/in/ui/components`); el color de la reserva rellena el evento y la **sala** se ve en la franja lateral (el tono por sala, `c0`–`c7`, es solo de la interfaz y no se guarda). El contenido del evento se adapta a su alto real con consultas de contenedor (emoji y horario; reservante; motivo) y el detalle completo está en el tooltip (ratón y foco de teclado, Esc lo cierra), en el panel de detalle (táctil) y en el nombre accesible. La aplicación no tiene modo oscuro (`color-scheme: light`).

**Granularidad de los huecos (30 minutos):** inicio, fin y duración mínima de la sala son múltiplos de 30 minutos. Una única constante por lado: `TimeSlot.MINUTES` (`domain.shared.vo`, usada por `BookingPolicy`, `Booking` y `Space`) y `SLOT_MINUTES` (`domain/shared/time.ts`, usada por `availability.ts`, `nextSlotStart`, `TimeSelect`, el calendario y «Lugares»); si cambia, cambiarla en las dos. Antes era de 15 minutos: las **reservas existentes fuera de la rejilla se respetan** (se muestran, se pueden finalizar y editar su motivo, color o emoji; `BookingPolicy.validate(..., timeUnchanged)` no exige la rejilla ni la duración mínima si el tramo y la sala no cambian, también al conservar una ocurrencia en una serie), pero moverlas o crear otras exige la rejilla nueva. Las salas guardadas con una duración mínima de 15 se leen subidas al siguiente múltiplo (`SpaceEntity.toDomain`); para unificar la base: `UPDATE space SET min_booking_minutes = CEIL(min_booking_minutes / 30.0) * 30 WHERE min_booking_minutes % 30 <> 0;` (el `DEFAULT` de `schema.sql` es ya 30).

Modificar una reserva: el dueño (o un administrador) puede mover una reserva que **aún no ha empezado** a otra sala, día u hora, o cambiar su motivo (`PUT /api/bookings/{id}`, caso de uso `UpdateBooking`). Se aplican las mismas reglas que al crear (futuro, 15 minutos, duración mínima, horario, cierres) y la restricción `booking_no_overlap`. En una serie (`PUT /api/bookings/{id}/series`, caso de uso `UpdateBookingSeries`, `scope` obligatorio: `THIS_OCCURRENCE`, `THIS_AND_FOLLOWING` o `ENTIRE_SERIES`, nunca por omisión) el servidor decide las ocurrencias afectadas; las que ya han empezado y las canceladas no se tocan jamás. A las demás solo se les aplican los campos que el usuario cambió respecto a la reserva seleccionada (`SeriesEdit`: desplazamiento de día, hora local de inicio, duración, sala, motivo, color y emoji), así que lo editado individualmente antes (otro motivo, otra sala) se conserva salvo que se edite ese mismo campo. Se valida cada ocurrencia (reglas, horario, cierres y solapes) antes de guardar y se guarda todo o nada; un conflicto responde 409 `SERIES_UPDATE_CONFLICT` con `conflicts[{bookingId,start,code}]`. La serie no se divide: sigue siendo la misma `series_id`. El formulario pregunta el alcance en `EditScopeDialog` antes de abrirse y lo muestra durante la edición. Con «esta y las siguientes» también se puede **redefinir el patrón** (`pattern`: días, periodicidad y final; `GET /api/bookings/{id}/series` lo deduce de las fechas con `RecurrencePattern.infer`, sin guardarlo en base de datos): `SeriesChangePlanner` calcula por fecha `KEEP`, `CREATE`, `CANCEL` o `CONFLICT` (se casan por día local; lo que ya no encaja se cancela, nunca se borra). `conflictPolicy` (`FAIL` por defecto, `SKIP_CONFLICTS`) decide qué hacer con los conflictos, tanto al crear (`POST /api/bookings/recurring`) como al modificar: solo se omiten los puntuales (`ConflictPolicy.isSkippable`: `SLOT_UNAVAILABLE` y `LOCATION_CLOSED`); una fecha nueva en conflicto no se crea y una existente se deja como estaba; la reserva seleccionada nunca se omite y la serie no puede quedar con menos de 2 reservas. Las vistas previas (`POST /api/bookings/recurring/preview` y `POST /api/bookings/{id}/series/preview`) devuelven el estado de cada fecha sin guardar nada y las muestra `SeriesPreviewPanel` antes de guardar si hay conflictos o cancelaciones. Un cambio de patrón envía un aviso de modificadas/creadas y otro de canceladas (el correo aún no lista las fechas omitidas). El `PUT /api/bookings/{id}` antiguo solo cambia esa ocurrencia. Para repetir motivo, color y emoji en **las siguientes** que aún no han empezado, `PUT /api/bookings/{id}/series-style` (caso de uso `UpdateBookingSeriesStyle`, un solo aviso; no toca día, hora ni sala; el formulario lo ofrece con la casilla «Aplicar … a esta y a las siguientes» y lo llama después del `PUT` de la propia reserva). Una reserva en curso solo se finaliza o amplía.

«Reservas» (antes «Mis reservas»; en la interfaz solo cambia el nombre, la ruta y los permisos son los mismos): tabla con histórico, filtros y paginación en el servidor (`GET /api/bookings/mine/search`, caso de uso `SearchMyBookings`; `GET /api/bookings/mine` se conserva intacto). Filtros: estado (`UPCOMING` por defecto = confirmadas que no han terminado, `PAST`, `CANCELLED`, `ALL`), sala (`spaceId`, varias) o lugar (`locationId`), rango de **inicio** (`from` incluido, `to` excluido), serie o suelta (`recurring`), texto en el motivo (`q`, el motivo es del dueño), orden por inicio (`dir`) y paginación (`page` desde 0, `size` por defecto 10, máximo 50). Respuesta `{items, page, size, total}`; cada elemento lleva además `locationId` y `status`. Los criterios son `BookingSearchCriteria` (dominio; valida y lanza `INVALID_SEARCH`, 422), la página es `PageResult` (dominio, sin tipos de Spring) y la consulta JPA vive en `BookingSpecifications` (adaptador). Frontend: `domain/booking/myBookingsFilter.ts` convierte los filtros de la persona (fechas de calendario) en la consulta usando la zona horaria del lugar, `useMyBookingsSearch` y los componentes `BookingsFilters`, `BookingsTable` (cada fila pasa a tarjeta en móvil) y `Pagination`. Solo las reservas confirmadas que no han terminado ofrecen acciones. El selector de sala solo ofrece las salas con reservas propias que cumplen el resto de filtros, calculadas en el servidor sobre **todas** las coincidencias (`GET /api/bookings/mine/spaces`, caso de uso `ListMyBookingSpaces`, `BookingPort.findSpaceIds`; ignora sala, orden y página); si la sala elegida deja de ser válida se quita del filtro con un aviso. El selector de salas para crear reservas no cambia. `Pagination` (compartida con «Seguridad») muestra Anterior · números con elipsis (`pageWindow`) · Siguiente; en móvil «Página X de Y» en lugar de los números. «Administración → Reservas» usa la misma búsqueda paginada pero de **cualquier persona** (`GET /api/admin/bookings/search`, caso de uso `SearchBookings`, `BookingPort.searchAll`; mismos filtros y `BookingsFilters`/`Pagination` en la UI, solo próximas); `GET /api/admin/bookings` se conserva intacto. En «Administración → Lugares» los espacios de cada lugar van ocultos de primeras (botón «Mostrar espacios»). «Privacidad» ya no está en el menú: la política legal (`Privacy.tsx`, pública desde la portada y el acceso) se abre desde «Mi perfil → Privacidad».

Perfil de usuario («Mi perfil», `ProfileController`): la persona edita su nombre, teléfono y cargo (opcionales los dos últimos; sin empresa mientras sea single-tenant), cambia su contraseña (pide la actual; debe cumplir `PasswordPolicy` y ser distinta de la actual) y sube o quita su foto. Un caso de uso por operación (`GetMyProfile`, `UpdateProfile`, `ChangePassword`, `SetProfilePhoto`, `RemoveProfilePhoto`, `GetProfilePhoto`). La foto vive en PostgreSQL (`user_photo`, `bytea`, entra en las copias de 14 días); el dominio (`ProfilePhoto`) solo admite JPEG, PNG o WebP detectados por su contenido y hasta 512 KB; el navegador la recorta y reduce a 256 px antes de subirla (`imageResize.ts`). La foto la ven solo su dueño y los administradores (`GET /api/users/{id}/photo`); el calendario sigue sin mostrar fotos ni correo. `/api/auth/me` lee del dominio, no de la sesión, para que nombre y foto no queden desfasados. Si se muestra la foto a más gente, hay que actualizar `Privacy.tsx`.

Notificaciones por correo (`domain.notification`): avisos de cuenta (solicitud, aprobación, rechazo, bloqueo, reactivación, eliminación, aviso a administradores), cambio de contraseña (por la persona o restablecida por un administrador: ese correo **nunca** lleva la contraseña temporal, que solo ve el administrador), perfil actualizado y reservas (creada, serie, modificada/finalizada/ampliada, cancelada). **Un correo por operación**, nunca uno por ocurrencia: una serie de N reservas es un correo con N eventos. Las reservas llevan invitación `.ics` (`REQUEST`; `CANCEL` al cancelar) con `UID` estable `booking-<id>@spabila` y `SEQUENCE` creciente. Los servicios guardan la operación y su aviso en **una transacción** (`UnitOfWorkPort`) en la bandeja `notification_outbox` (PostgreSQL); `NotificationScheduler` (`bootstrap`) llama cada 30 s a `DispatchPendingNotifications`, que envía con `FOR UPDATE SKIP LOCKED`, reintenta con espera 1/5/30/120 min, marca `FAILED` tras 5 intentos y purga lo enviado a los 14 días. Un fallo de SMTP nunca rompe la operación. Sin `SPABILA_MAIL_HOST` y `SPABILA_MAIL_FROM` no se envía nada. En desarrollo, Mailpit (`compose.dev.yaml`, bandeja en :8025). El motivo de la reserva solo va al dueño; los logs no llevan correos ni contenido. Si cambian los correos, actualizar `Privacy.tsx`. Sin campana en la app ni recordatorios (fuera de esta entrega).

**Configuración de los avisos** (`NotificationGate` en `application.notification`, `NotificationPolicy` en el dominio; todo aviso pasa por la puerta **antes** de encolarse, así lo desactivado ni se guarda). Dos niveles: *preferencias por persona* (`NotificationPreferences`, tabla `user_notification_preferences`, sin fila = valores por defecto; `GET`/`PUT /api/profile/notifications`; UI en «Mi perfil → Avisos por correo») y *ajustes globales* del superadministrador (`NotificationSettings`, tabla de una fila `notification_settings`; `GET`/`PUT /api/admin/notifications/settings` y `GET /api/admin/notifications/usage` con los enviados en 24 h y 14 días; UI en «Administración → Correos»). Reglas: **por defecto nadie recibe correo de lo que hace él mismo** (`notifyOwnActions`, false: crear, modificar, finalizar, ampliar o cancelar su reserva, editar su perfil); sí recibe el de lo que cambia otra persona (`notifyBookings`, true; p. ej. un gestor cancela su reserva); `attachInvite` (true) quita el `.ics` de los avisos de reservas; `notifyAdminAlerts` (true) para solicitudes nuevas. Los avisos de **cuenta y seguridad** (aprobación, rechazo, bloqueo, reactivación, eliminación, cambio o restablecimiento de contraseña) **no se pueden desactivar** por persona; solo los detiene el interruptor general (`emailsEnabled`) del superadministrador. Para bases ya creadas: `CREATE TABLE notification_settings (...)` y `user_notification_preferences (...)` (ver `schema.sql`). Si cambia, actualizar `Privacy.tsx`.

Gestión de cuentas por el administrador («Administración → Usuarios»), además de aprobar, rechazar, bloquear y reactivar:
- **Eliminar** (solo superadministrador; `DELETE /api/admin/users/{id}`, `DeleteUser`): borrado real de la cuenta, su foto y **todas** sus reservas (pasadas, futuras y de series) en una transacción (`BookingPort.deleteByUser`, `UserPort.delete`); la UI pide confirmación. Un correo `ACCOUNT_DELETED`. Si cambian las FK de `booking`, revisar este flujo.
- **Restablecer contraseña** (solo superadministrador; `POST /api/admin/users/{id}/password-reset`, `ResetUserPassword`): el servidor genera una contraseña temporal (`TemporaryPassword`, dominio, cumple `PasswordPolicy`), que **solo** viaja en esa respuesta (`Cache-Control: no-store`; ni logs ni correo) y el administrador entrega por otro canal. Marca `app_user.must_change_password` y `credentials_reset_at`. Correo `PASSWORD_RESET_BY_ADMIN` sin la contraseña. Mientras la marca esté activa, `ActiveUserFilter` solo permite `/api/auth/me`, cerrar sesión y `PUT /api/profile/password` (el resto responde 403 `PASSWORD_CHANGE_REQUIRED`) y `/api/auth/me` devuelve `mustChangePassword` (el frontend muestra `ChangeTemporaryPassword`). El filtro también cierra las sesiones abiertas antes de `credentials_reset_at` (el login guarda `SessionKeys.LOGIN_AT`). `updatePasswordHash` (cambio propio) quita la marca.
- En ambos casos, como en el cambio de estado: no se actúa sobre la propia cuenta (`CANNOT_CHANGE_SELF`) ni sobre un administrador (`ADMIN_PROTECTED`). Para bases ya creadas: `ALTER TABLE app_user ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN credentials_reset_at TIMESTAMPTZ;`. Si cambia, actualizar `Privacy.tsx`.

Cierres puntuales (festivos, obras): los crea el administrador y los ve cualquier usuario (`GET /api/catalog/locations/{id}/closures`: solo tramo y motivo). El calendario los pinta (ámbar con rayas, distinto del horario habitual) y los formularios no ofrecen esas horas; la autoridad sigue siendo el servidor.

Cierres semanales por franja horaria («Administración → Lugares → Cierres», además de los puntuales): una franja local (p. ej. 13:30–15:30) que se repite los **días de la semana** elegidos (L M X J V S D, el mismo selector `WeekdayPicker` que las reservas recurrentes), con rango de fechas opcional («desde» / «hasta», ambos incluidos) y motivo. Sirve para la hora de comida o para cerrar solo sábados y domingos. Dominio: `RecurringClosure` (`domain.location.model`, record inmutable; `appliesOn`, `overlaps`) dentro de `LocationSchedule.recurringClosures`, que `violation` aplica igual que los puntuales (`LOCATION_CLOSED`); crear uno que choque con reservas futuras falla con `AffectsBookingsException`. Un caso de uso por operación (`AddRecurringClosure`, `ListRecurringClosures`, `RemoveRecurringClosure`), puerto `RecurringClosurePort`, tabla `location_recurring_closure` (días como nombres de `DayOfWeek` separados por comas) y endpoints `/api/admin/locations/{id}/recurring-closures` (admin) y `GET /api/catalog/locations/{id}/recurring-closures` (todos: solo días, franja, fechas y motivo). Los cierres puntuales siguen siendo **un único tramo continuo** de fecha y hora a fecha y hora: no sirven para repetir una franja cada día. Frontend: `recurringClosureRanges` y `closuresOn` (`domain/booking/availability.ts`) calculan las franjas de un día (el calendario las pinta en ámbar como los puntuales y los formularios no ofrecen esas horas); si cambia la regla, cambiarla en `RecurringClosure.java` **y** en `availability.ts`. Para bases ya creadas hay que crear la tabla (ver `schema.sql`).

Identidad del sitio («Administración → Sitio», solo superadministrador): define el **nombre de la compañía** (opcional, hasta 100 caracteres, `SiteName`) y sube un **logo** (`SiteLogo`: JPEG, PNG o WebP detectados por contenido, hasta 512 KB; sin SVG; el navegador lo reduce a 512 px sin recortar, `prepareLogo`). Se muestran **junto** al logo de spabila (que nunca se sustituye) en la cabecera, la portada y el acceso (`Logo` con `site`). Un único sitio (single-tenant): tablas de una fila `site` (nombre) y `site_logo` (imagen aparte, `bytea`, entra en las copias de 14 días). Un caso de uso por operación (`GetSiteInfo`, `GetSiteLogo`, `UpdateSiteName`, `SetSiteLogo`, `RemoveSiteLogo`; dominio `domain.site`). **Lectura pública** sin sesión (`GET /api/site`, `GET /api/site/logo`, porque portada y acceso son anteriores al login); escritura solo en `/api/admin/site` y `/api/admin/site/logo`. Si cambia, actualizar `Privacy.tsx`.

### Identidad visual

- Colores oficiales: azul profundo `#102D50`, turquesa `#16B8B5`, gris oscuro `#343D48` y blanco. En Tailwind: `brand-*` (escala del azul profundo; `brand-600` = `#102D50`) y `accent-*` (turquesa). El turquesa no lleva texto blanco encima (no llega a 4,5:1): va en el logo, en fondos suaves o con texto oscuro.
- Activos en `frontend/public/brand/` (logo horizontal, icono de app y versión monocromática) y `frontend/public/favicon.svg`. En el icono de app el segundo trazo es **blanco** (en el SVG original venía azul sobre azul y no se veía).
- Componente `Logo`/`LogoMark` (`adapters/in/ui/components/Logo.tsx`); el nombre va en texto «spabila» con la fuente `font-brand` (Montserrat/Poppins si el equipo las tiene; no se cargan de un CDN).
- Antes del acceso hay una portada pública comercial (`pages/Landing.tsx`, sin router: el estado `guest` de `App.tsx` decide la pantalla). Lema de la portada: «Tus espacios, mejor organizados.» (el lema «Tu espacio, tu momento.» sigue en el acceso y en el logo). Secciones, en este orden: hero, problema/solución, funcionalidades, casos de uso (escenarios ilustrativos, nunca clientes ni testimonios), cómo funciona, preguntas frecuentes (`<details>`) y cierre; cabecera fija con anclas `#id` (menú móvil con Esc) y pie con la política de privacidad. «Crear cuenta» abre el registro e «Iniciar sesión» el acceso. No hay «Solicitar información» porque no existe canal de contacto: no inventar correo ni formulario. La previsualización del calendario es una ilustración con datos de ejemplo, no una captura. El texto solo anuncia lo implementado (reservas recurrentes **semanales**; el correo nunca se muestra): si cambian las funciones, revisarlo. El título y la descripción SEO están en `frontend/index.html` y el título de pestaña en `App.tsx`.

Fuera del MVP: recurrencia diaria, mensual o anual, excepciones dentro de una serie (saltar un festivo), recordatorios y preferencias de notificación, informes, vista mensual, recuperación de contraseña por autoservicio («olvidé mi contraseña»), empresas u organizaciones por usuario y multi-tenant. No implementarlo sin pedirlo.

## Stack

| Pieza | Elección |
|---|---|
| Lenguaje | Java **17** (`maven.compiler.release` 17). No usar APIs ni sintaxis de Java 21+ (pattern matching en `switch`, `record patterns`, `SequencedCollection`, virtual threads…) |
| Framework | Spring Boot **3.5.0** (propiedad `spring-boot.version` del POM raíz, importada con `spring-boot-dependencies`) |
| Construcción | Maven multimódulo en `backend/` (`mvn`, sin Maven Wrapper por ahora) |
| Persistencia | PostgreSQL 17 con Spring Data JPA. Esquema en `deployment/db/schema.sql` (`ddl-auto: validate`; **Hibernate no crea el esquema**) |
| Seguridad | Spring Security (sesión + CSRF por cookie), BCrypt vía `spring-security-crypto` |
| API | REST con Spring Web MVC, errores como `ProblemDetail` (RFC 9457) |
| Frontend | React 18 + TypeScript 5.6 + Vite 6 + Tailwind CSS 4 (`@tailwindcss/vite`) + `lucide-react`, mobile-first |
| Despliegue | Docker Compose (`deployment/`), Caddy como proxy con HTTPS |
| Tests | JUnit 5, Mockito y AssertJ; `spring-boot-starter-test` y `spring-security-test` solo en los adaptadores. ArchUnit: descartado (ver «Reglas de arquitectura») |

Reglas sobre versiones:
- **Spring Boot 3.5.x y Java 17 son el techo del proyecto.** Los starters son los de Boot 3: `spring-boot-starter-web`, `-security`, `-validation`, `-data-jpa`. Paquetes `jakarta.*`, Jackson 2 (`com.fasterxml.jackson`).
- Las versiones de las dependencias gestionadas por Boot **no se fijan** a mano. Solo se declaran en el POM raíz las que Boot no gestiona (plugins de Maven y los artefactos internos `spabila-*`).
- **No inventar versiones ni subir Java/Boot sin permiso.** Si una versión no se resuelve o hay duda de compatibilidad, preguntar.
- Lombok no se usa en el proyecto. No añadirlo sin pedirlo (en el dominio, nunca).

## Organización del repositorio

```text
spabila-app/
├── backend/                  Monolito modular Maven (POM agregador y padre)
│   ├── pom.xml               com.spabila:spabila-parent
│   ├── domain/               Núcleo: modelo, reglas, errores, casos de uso (port/in) y puertos de salida (port/out)
│   ├── application/          Servicios de aplicación: uno por caso de uso. Sin Spring
│   ├── api-rest/             Adaptador de entrada: controladores REST, seguridad web, manejo de errores
│   ├── persistence-postgres/ Adaptador de salida: JPA, entidades, mappers, *Adapter
│   ├── password-bcrypt/      Adaptador de salida: hashing de contraseñas
│   ├── mail-smtp/            Adaptador de salida: correo por SMTP, plantillas e invitaciones .ics
│   ├── captcha-turnstile/    Adaptador de salida: verificación del captcha (Cloudflare Turnstile)
│   └── bootstrap/            Arranque Spring Boot y cableado de beans. Único módulo que produce el JAR
├── frontend/                 React + TypeScript + Vite, con la misma arquitectura hexagonal (ver «Estructura hexagonal del frontend»)
├── deployment/               schema.sql, seed.sql, Dockerfiles, Caddyfile, compose*.yaml, backups
├── README.md
└── CLAUDE.md
```

### Identificadores Maven

- `groupId`: `com.spabila`. `artifactId` con prefijo: `spabila-<módulo>` (`spabila-domain`, `spabila-api-rest`…). El directorio no lleva prefijo.
- Todos los módulos heredan de `spabila-parent` y las dependencias entre módulos se declaran con su versión en el `dependencyManagement` del padre (`${project.version}`).
- Un módulo nuevo se da de alta en **tres sitios**: `<modules>` del padre, `dependencyManagement` del padre y dependencias de `bootstrap`.
- El JAR ejecutable es `bootstrap/target/spabila.jar`.

### Comandos

`./spabila.sh` (raíz) funciona con **Docker o Podman** (`SPABILA_ENGINE=podman`; por defecto Docker si está instalado): los Compose y Dockerfiles usan imágenes `docker.io/...` completas y montajes `:z`, y deben seguir valiendo para ambos. Instala, arranca y para todo el entorno de desarrollo: `setup`, `build`, `start`, `stop`, `restart`, `status`, `logs`, `reset`, `test` y `prod install|up|stop|down|restart|status|logs|update|backup` para producción en Docker (opciones en el `README.md`). Los comandos de abajo son los de cada pieza.

```bash
docker compose -f deployment/compose.dev.yaml up -d     # PostgreSQL de desarrollo con el esquema
cd backend && mvn verify                                 # compila todo y pasa los tests
cd backend && mvn -pl <módulo> -am verify                # un solo módulo y lo que necesita
cd frontend && npm install && npm run dev                # web en :5173 (proxy a /api)
cd frontend && npm run build                             # tsc -b && vite build
```

Para recrear la base: `docker compose -f deployment/compose.dev.yaml down -v`.

## Estructura hexagonal

### Dependencias entre módulos (las impone Maven)

```text
domain                 ← sin dependencias de producción (ni Spring ni JPA ni Lombok)
application            → domain
api-rest               → domain, Spring Web MVC, Security, Validation
persistence-postgres   → domain, Spring Data JPA, PostgreSQL (runtime)
password-bcrypt        → domain, spring-security-crypto
mail-smtp              → domain, spring-boot-starter-mail
captcha-turnstile      → domain, spring-context, jackson-databind
bootstrap              → todos los anteriores; único con spring-boot-maven-plugin
```

- **Cada adaptador vive en su propio módulo Maven**, al mismo nivel que `domain`, `application` y `bootstrap`; también los de entrada. **Nada de un único módulo `infrastructure`.** Un adaptador nuevo (correo, cola, cliente HTTP…) es un módulo nuevo `<capacidad>-<tecnología>`.
- Los adaptadores **no dependen entre sí** ni dependen de `application`. Dependen solo de `domain`.
- `api-rest` **no depende** de `persistence-*` ni de ningún adaptador de salida, ni al revés.
- `application` y `domain` no pueden importar Spring, JPA ni Jackson: si alguien lo hace, **el módulo no debe compilar** porque la dependencia no está en su POM. No añadir dependencias a esos POM para «arreglarlo».
- Solo `bootstrap` produce el JAR ejecutable y conoce todos los módulos.

### Contenido de cada módulo

| Módulo | Paquetes (raíz `com.spabila...`) | Contenido |
|---|---|---|
| `domain` | `domain.<agregado>.model`, `.command`, `.port.in`, `.port.out`, `.service`; `domain.shared.error`, `domain.shared.vo` | Agregados `booking`, `location`, `space`, `user`, `availability`. Modelo, comandos y consultas (`records`), casos de uso (`*UseCase`), puertos de salida (`*Port`), `BookingPolicy`, `TimeInterval`, excepciones (`DomainException`, `NotFoundException`, `RuleViolationException`, `AffectsBookingsException`) |
| `application` | `application.<agregado>.usecase` | `*Service` que implementan un `*UseCase`. Sin anotaciones de Spring |
| `api-rest` | `api.rest`, `api.rest.security` | `*Controller`, `ApiExceptionHandler`, `SecurityConfig`, filtros, `AppPrincipal`. Clases de paquete privado siempre que sea posible |
| `persistence-postgres` | `persistence.postgres` | `Postgres*Adapter`, `*Entity` (con `toDomain`), `*JpaRepository` |
| `password-bcrypt` | `password.bcrypt` | `BcryptPasswordHasherAdapter` |
| `captcha-turnstile` | `captcha.turnstile` | `TurnstileCaptchaAdapter` (`CaptchaPort`) |
| `mail-smtp` | `mail.smtp` | `SmtpEmailSenderAdapter`, `EmailTemplates`, `IcsWriter` |
| `bootstrap` | `com.spabila`, `com.spabila.config` | `ApplicationStarter`, `*UseCaseConfig` (uno por agregado), `CommonConfig` (`Clock`…), `AdminSeeder`, `application.yml` |

**`ApplicationStarter` está en el paquete raíz `com.spabila`**, de modo que el escaneo de componentes alcanza `api.rest` y `persistence.postgres`. Los servicios de `application` no se escanean: se registran a mano en `bootstrap`.

Nota de diseño que hay que respetar y saber explicar: **los puertos de entrada (`port.in`) y de salida (`port.out`) viven los dos en `domain`**. Es una variante válida: lo que importa es que el núcleo define los puertos y la tecnología los implementa.

### Nomenclatura

| Pieza | Convención | Ejemplo |
|---|---|---|
| Caso de uso (puerto de entrada) | `<Verbo><Objeto>UseCase`, un único método `execute` | `CreateBookingUseCase.execute(CreateBookingCommand)` |
| Servicio de aplicación | `<Verbo><Objeto>Service implements <Verbo><Objeto>UseCase` | `CreateBookingService` |
| Comando / consulta | `record` con tipos de dominio o primitivos | `CreateBookingCommand`, `ListCalendarQuery` |
| Puerto de salida | `<Capacidad>Port`, por **capacidad, nunca por tecnología** | `BookingPort`, `PasswordHasherPort` |
| Adaptador de salida | `<Tecnología><Capacidad>Adapter`, un puerto cada uno | `PostgresBookingAdapter` |
| Detalles técnicos del adaptador | `*Entity`, `*JpaRepository` (no son puertos) | `BookingEntity`, `BookingJpaRepository` |
| Adaptador de entrada | `<Contexto>Controller` | `BookingController` |
| Configuración de casos de uso | `<Agregado>UseCaseConfig` en `bootstrap` | `BookingUseCaseConfig` |

Los puertos de salida **no** se llaman `*Repository`; ese sufijo queda para los repositorios de Spring Data, que son un detalle interno del adaptador.

## Reglas de arquitectura (no romperlas)

1. **Un caso de uso = una responsabilidad = una operación** (`execute`). No agrupar en `Manage*`, `*Facade` ni `*Service` con varias operaciones. Una operación nueva es una interfaz `*UseCase` nueva, un `*Service` nuevo y un `@Bean` nuevo.
2. `domain` no depende de `application`, de adaptadores ni de ningún framework. Solo JDK.
3. `application` no depende de adaptadores ni de Spring. Los servicios llevan **inyección por constructor**, sin anotaciones, y se registran como `@Bean` en `bootstrap`.
4. Los puertos hablan en tipos de dominio, **nunca** en entidades JPA, DTOs de la API, ni tipos de Spring (`Page`, `Pageable`, `ResponseEntity`…).
5. Los adaptadores solo traducen y no contienen reglas de negocio. Mapeo (`Entity` ↔ dominio), consultas, transacciones técnicas y detalles de la tecnología viven en el adaptador. Ninguna entidad JPA sale de `persistence-postgres`.
6. **Un adaptador, un puerto:** cada `*Adapter` implementa una única interfaz de puerto. Si dos adaptadores comparten lógica técnica, se extrae a una clase auxiliar que no es un puerto.
7. **Las reglas viven en el dominio** (`Booking`, `BookingPolicy`, `LocationSchedule`, `User`…), no en controladores, servicios de aplicación ni SQL. Los servicios solo orquestan: cargar por puertos, invocar el dominio, guardar.
8. **El modelo de dominio es inmutable:** `record`s sin setters; un cambio de estado devuelve un objeto nuevo (`space.withActive(false)`). Las invariantes se validan en el constructor canónico. Sin Lombok.
9. **Errores:** el dominio lanza excepciones propias (`DomainException` y derivadas, con `code()`). Se traducen a HTTP **solo** en `api-rest` (`ApiExceptionHandler` → `ProblemDetail`). El dominio y `application` no conocen `HttpStatus` ni `ResponseStatusException`.
10. **El reloj se inyecta** (`Clock`), nunca `Instant.now()` ni `LocalDate.now()` en dominio o aplicación. Así los tests son deterministas.
11. Los controladores solo: validar la forma de la petición (Bean Validation), construir el comando, llamar a un `*UseCase` y mapear la respuesta. Inyectan **interfaces de caso de uso**, nunca servicios concretos ni puertos de salida.
12. Seguridad web (autenticación, CSRF, roles) en `api-rest`. La autorización de negocio («solo el dueño cancela su reserva», «usuario activo») es regla de dominio/aplicación.
13. La **base de datos es parte del contrato**: cambios de esquema → `deployment/db/schema.sql` (y `seed.sql` si procede), compatibles hacia atrás y sin romper la restricción `booking_no_overlap`. No tocar `ddl-auto: validate`.
14. Los contratos de la API REST son estables: solo añadir campos u operaciones; no renombrar ni eliminar. Los errores salen como `ProblemDetail` con el `code` de la excepción de dominio.
15. Privacidad por diseño: las proyecciones que ven otros usuarios (calendario) no incluyen el correo; sí el nombre, el motivo, el color y el emoji de la reserva.

**ArchUnit: descartado por ahora (decisión del usuario).** En el backend las fronteras las imponen solo las dependencias de Maven. No añadirlo ni proponerlo de nuevo salvo que se pida. Lo que Maven no ve (puertos con tipos de adaptadores, un puerto por adaptador, controladores que inyectan servicios) se revisa a mano.

## Estructura hexagonal del frontend

El frontend sigue **la misma arquitectura que el backend**: un núcleo sin framework, puertos que define el núcleo, adaptadores que los implementan y una raíz de composición. Es un único paquete npm/Vite, así que, a diferencia del backend, **Maven no impone las fronteras: las imponen carpetas, convenciones y una regla de lint** (ver «Pendiente» más abajo).

```text
frontend/src/
├── domain/                       Núcleo. TypeScript puro: sin React, sin fetch, sin DOM
│   └── <agregado>/               booking, location, space, user, availability, shared
│       ├── model.ts              Tipos y funciones puras (reglas, cálculo de huecos, horarios)
│       ├── errors.ts             Errores de dominio (con `code`, igual que el backend)
│       └── port/
│           ├── in/               Casos de uso: `<Verbo><Objeto>UseCase`, una operación `execute`
│           └── out/              Puertos de salida: `<Capacidad>Port`
├── application/
│   └── <agregado>/usecase/       `<verbo><Objeto>.ts`: un caso de uso por fichero, sin React
├── adapters/
│   ├── in/
│   │   └── ui/                   Adaptador de entrada: React
│   │       ├── App.tsx           Navegación y sesión
│   │       ├── pages/            Pantallas (Calendar, MyBookings, Auth, Privacy, admin/*…)
│   │       ├── components/       Componentes de presentación reutilizables (Tabs, Message, TimeSelect…)
│   │       ├── kit/              Kit de diseño (Button, Card, Field, Input…)
│   │       └── hooks/            Un hook por consulta: `useCalendar`, `useSession`…
│   └── out/
│       └── http-api/             Adaptador de salida hacia la API REST
│           ├── HttpClient.ts     fetch, CSRF, errores `ProblemDetail`
│           ├── dto.ts            Tipos de la API (forma de la red)
│           └── Http<Capacidad>Adapter.ts   Implementa un puerto; mapea DTO ↔ dominio
├── bootstrap/                    Composición: crea adaptadores y casos de uso y los expone a la UI
│   ├── container.ts              Único sitio que conoce adaptadores y casos de uso a la vez
│   └── UseCaseProvider.tsx       Contexto de React con los casos de uso
├── main.tsx                      Arranque (monta el árbol con el provider)
└── index.css                     Tailwind y estilos del calendario
```

### Dependencias entre capas

```text
domain               ← sin dependencias (ni React, ni fetch, ni librerías de UI)
application          → domain
adapters/in/ui       → domain (tipos y puertos de entrada), React
adapters/out/http-api→ domain (implementa port/out)
bootstrap            → todo; único que une adaptadores con casos de uso
```

- `adapters/in/ui` **no importa** `adapters/out/*` ni `application`: recibe los casos de uso ya construidos a través del contexto de `bootstrap`.
- Los adaptadores **no se importan entre sí**.
- `domain` y `application` no pueden importar `react`, `fetch`, `window`, `document` ni `localStorage`.

Nombres del dominio del frontend: `Managed*` (`ManagedLocation`, `ManagedSpace`, `ManagedUser`) son las vistas de administración (con `active`/`status`); `CatalogLocation` es la vista pública de reserva; `UpcomingBooking` es la reserva próxima vista por un administrador. Los comandos se llaman `<Verbo><Objeto>Command` y las consultas `<Verbo><Objeto>Query`. No usar `Location` a secas: choca con el tipo global del DOM.

### Equivalencias con el backend

| Backend | Frontend |
|---|---|
| `domain` (`model`, `port.in`, `port.out`, `shared.error`) | `src/domain/<agregado>/` |
| `application` (`*Service` por caso de uso) | `src/application/<agregado>/usecase/` |
| `api-rest` (adaptador de entrada) | `src/adapters/in/ui/` |
| `persistence-postgres` (adaptador de salida) | `src/adapters/out/http-api/` |
| `bootstrap` (`*UseCaseConfig`) | `src/bootstrap/container.ts` |
| `*UseCase.execute(command)` | caso de uso con una única función `execute(command)` |
| `*Port` / `*Adapter` | `<Capacidad>Port` / `Http<Capacidad>Adapter` |
| `ApiExceptionHandler` → `ProblemDetail` | `HttpClient` traduce `ProblemDetail` → error de dominio por `code` |

### Reglas del frontend (no romperlas)

1. **Un caso de uso = una operación** (`execute`). Un caso de uso por fichero, sin agrupar en `*Manager`, `useBookings` gigantes ni servicios con varias operaciones.
2. Los casos de uso se crean con una **función fábrica** que recibe sus puertos (`createBookingUseCase({ bookings, clock })`); sin estado global ni singletons importados.
3. **Las reglas viven en `domain`** (solapes, horario del sitio, cierres, huecos de 30 minutos, quién puede cancelar). Los componentes no las reimplementan: las invocan. La validación de formulario de la UI es ayuda al usuario; la autoridad es el backend.
4. **Ningún componente llama a `fetch`** ni conoce URLs, cabeceras o CSRF. Solo `adapters/out/http-api`.
5. Los puertos hablan en **tipos de dominio**, nunca en DTOs de la API. El adaptador HTTP mapea en los dos sentidos. Si el backend renombra un campo, solo cambia el adaptador.
6. **Errores:** el adaptador traduce `ProblemDetail` a errores de dominio por `code` (`SLOT_UNAVAILABLE`, `EMAIL_TAKEN`…). La UI decide el mensaje en español y la presentación; el dominio no lleva textos de interfaz.
7. **El reloj y la zona horaria se pasan como dependencia** (`Clock`/función `now`); nada de `new Date()` suelto en dominio o aplicación. La conversión a zona del sitio se hace en `domain/shared/time.ts`, no en componentes. `architecture.test.ts` lo comprueba.
8. Los **hooks de UI** son el adaptador: llaman a un caso de uso y gestionan carga, error y resultado. Las **consultas** son un hook por consulta (`useCalendar`, `useMyBookings`, `useAgenda`, `useCatalog`). Las **operaciones de escritura** (crear, cancelar, ampliar…) se invocan desde el manejador del evento con el caso de uso de `useUseCases()` (la pantalla ya gestiona su `busy`/error/mensaje). Nada de un hook por pantalla que lo haga todo.
9. Componentes de presentación (`components/`) sin lógica de negocio ni acceso a casos de uso: reciben datos y callbacks por props.
10. Privacidad: el tipo de dominio de las reservas ajenas (entrada de calendario) **no tiene** campo de correo (sí motivo, color y emoji). Así la UI no puede mostrarlo por error.
11. Los **contratos** son los de la API REST del backend. Los tipos de `dto.ts` reflejan exactamente la respuesta; no se inventan campos.

### Estado actual y migración

**La migración del frontend está completa.** Estado por agregado:

| Pieza | Estado |
|---|---|
| `booking` (calendario, formulario, mis reservas, cancelar/finalizar/ampliar, reservas recurrentes) y catálogo | ✅ Migrado: `domain/booking`, `domain/location`, `application/*/usecase`, `adapters/out/http-api` (`HttpBookingAdapter`, `HttpCatalogAdapter`), `adapters/in/ui` y `bootstrap` |
| `time.ts` (zona horaria, calendario) | ✅ En `domain/shared/time.ts` |
| Administración: lugares, salas, horarios, cierres, usuarios y reservas próximas | ✅ Migrada: `domain/location`, `domain/space`, `domain/user`, puertos `LocationPort`, `OpeningHoursPort`, `ClosurePort`, `SpacePort`, `UserPort` (y `BookingPort.listUpcoming`), adaptadores `Http*Adapter` y pantallas en `adapters/in/ui/pages/admin` |
| Sesión (`GetCurrentUser`, `AuthenticateUser`, `LogoutUser`, `RegisterUser`; `SessionPort`, `HttpSessionAdapter`, hook `useSession`) | ✅ Migrada |
| Presentación compartida (`App.tsx`, `Auth`, `Privacy`, `components/`, `kit/`) | ✅ Dentro de `adapters/in/ui`. **`src/api.ts` ya no existe** |

- Todo el código nuevo se escribe con esta estructura. **No crear un `api.ts` ni llamar a `fetch` desde la UI**: una operación nueva es puerto + caso de uso + método en el adaptador de su agregado + cableado en `bootstrap/container.ts`.
- Alias `@/` = `src/` (configurado en `tsconfig.json` y `vite.config.ts`). Úsalo para cruzar de capa; dentro de una misma carpeta, importes relativos.

### Pruebas del frontend

- `npm test` (Vitest): reglas de `domain` (horarios, huecos de 30 min, zona horaria y cambio de hora), adaptadores HTTP con cliente simulado (rutas, cuerpos y mapeo exactos de la API, privacidad del calendario), composición y **`architecture.test.ts`**, que hace de ArchUnit: `domain` y `application` sin React/`fetch`/`window`/`new Date()`, y la UI sin importar adaptadores de salida.
- `npm run test:e2e`: regresión de extremo a extremo con los casos de uso reales contra la API real. `session.e2e`: sin sesión, entrar (y contraseña incorrecta), usuario actual y salir. `booking.e2e`: crear, calendario, agenda, conflicto `SLOT_UNAVAILABLE`, cancelar y serie. `admin.e2e`: listados, horario idempotente y cierre añadido y eliminado (sin crear lugares ni salas). Solo corre con `SPABILA_E2E_URL`, `SPABILA_E2E_EMAIL` y `SPABILA_E2E_PASSWORD`; usa fechas lejanas y deshace lo que crea (las reservas canceladas quedan como `CANCELLED`). Solo contra una base de desarrollo.

### Lint de capas

`npm run lint` (ESLint 10 + `typescript-eslint`, configuración en `frontend/eslint.config.js`) hace cumplir las fronteras entre capas con `no-restricted-imports`, `no-restricted-globals` y `no-restricted-syntax`. No es un linter de estilo: solo comprueba arquitectura. Funciona con importes con alias (`@/…`) y relativos.

| Capa | Prohibido |
|---|---|
| `domain` | `react`, `react-dom`, `lucide-react`; `adapters/`, `application/`, `bootstrap/`; `fetch`, `window`, `document`, `localStorage`, `sessionStorage`, `navigator`, `location`; `new Date()` sin argumentos y `Date.now()` |
| `application` | React; `adapters/`, `bootstrap/`; las mismas globales y el mismo reloj implícito |
| `adapters/out` | React; `adapters/in/`, `application/`, `bootstrap/` |
| `adapters/in` (UI) | `adapters/out/`, `application/`, `bootstrap/container`; `fetch` |

Los tests (`*.test.ts`) quedan fuera de estas reglas. `src/architecture.test.ts` repite las comprobaciones principales dentro de `npm test` como red de seguridad. Una violación se corrige moviendo el código a la capa que toca, **nunca** con `eslint-disable`. Si hay una excepción legítima, se discute y se cambia la configuración, no se silencia en el fichero.

## Cómo añadir una funcionalidad (receta)

1. **Dominio:** modelo o regla en `domain.<agregado>.model` (o `service`), comando/consulta como `record` en `.command`, `<Verbo><Objeto>UseCase` en `.port.in` y, si hace falta una capacidad nueva, `<Capacidad>Port` en `.port.out`. Test unitario del dominio, sin Spring.
2. **Aplicación:** `<Verbo><Objeto>Service` en `application.<agregado>.usecase`. Test con Mockito de los puertos y `Clock` fijo.
3. **Adaptadores de salida:** implementar el puerto en su módulo (`Postgres<Capacidad>Adapter`) con su mapper. Si el esquema cambia, actualizar `schema.sql`.
4. **Adaptador de entrada:** endpoint en el controlador que corresponda; traducir las excepciones nuevas en `ApiExceptionHandler` si hay códigos nuevos.
5. **Bootstrap:** `@Bean` del caso de uso en `<Agregado>UseCaseConfig`.
6. **Frontend** (misma secuencia, ver «Estructura hexagonal del frontend»): modelo/regla y puertos en `domain/<agregado>`; caso de uso en `application/<agregado>/usecase`; método en el `Http<Capacidad>Adapter` con su mapeo DTO ↔ dominio; hook `use<Verbo><Objeto>` y pantalla en `adapters/in/ui`; cableado en `bootstrap/container.ts`.
7. `cd backend && mvn verify` en verde y comprobar a mano contra PostgreSQL de `compose.dev.yaml`.

## Buenas prácticas de desarrollo

### Java

- Java 17: `record`, `sealed`, bloques de texto, `switch` con expresiones y `instanceof` con patrón (de Java 16). Nada de preview ni de Java 21+.
- Inmutabilidad por defecto: campos `final`, colecciones devueltas con `List.copyOf` / `toList()`.
- `Optional` solo como retorno de métodos de búsqueda (`findById`); nunca como parámetro ni campo. No devolver `null` en colecciones.
- Inyección por constructor, sin `@Autowired` en campos. Clases de adaptador y de configuración con visibilidad de paquete cuando sea posible.
- Sin `catch` genéricos que oculten errores; sin `System.out`. Logs con SLF4J y sin datos personales (correo, contraseña, motivo de reserva).
- Tiempos con `Instant` y `Clock`; zona horaria solo en los bordes (presentación y horario del sitio).

#### Orden de atributos y parámetros (Java)

Detalle y ejemplo en la skill `spabila-back-java-member-ordering`.

- **Atributos**, al inicio de la clase, de mayor a menor exposición y con los `final` antes que los mutables dentro de cada grupo: constantes (`static final`: `public` → `protected` → paquete → `private`), variables `static` (mismo orden) y atributos de instancia (mismo orden).
- **Parámetros** de constructores y métodos, de lo indispensable a lo opcional: 1) identificadores y claves; 2) datos principales de negocio; 3) dependencias y contexto (`Clock`, configuración); 4) atributos secundarios o descriptivos; 5) opcionales, flags, lambdas y varargs al final.
- **Desempate** con el mismo peso: primitivos e inmutables básicos → objetos de dominio → colecciones → interfaces funcionales.
- **Simetría:** el constructor principal recibe los parámetros en el mismo orden en que se declaran los atributos de instancia.
- **Sobrecarga telescópica:** los parámetros añadidos van siempre a la derecha.
- **Más de 4 parámetros:** `record` u objeto de parámetros (o *Builder*).
- Si esta regla choca con una regla de arquitectura (p. ej. los puertos que recibe un `*Service`), prevalece la de arquitectura y se avisa.

### Tests

- **Dominio:** JUnit 5 + AssertJ si ya está disponible, sin Spring ni mocks (los records se comparan por valor).
- **Aplicación:** Mockito sobre los puertos de salida, `Clock.fixed(...)`. Se prueba el flujo y los errores, no los getters.
- **`persistence-postgres`:** `@SpringBootTest` contra la PostgreSQL real de `compose.dev.yaml`, en una base **aparte** `spabila_test` que `TestDatabase` crea y recrea desde `deployment/db/schema.sql` en cada ejecución (se niega a tocar una base cuyo nombre no acabe en `_test`; configurable con `SPABILA_TEST_DB_URL/USER/PASSWORD`). Las pruebas no son transaccionales (una violación de `booking_no_overlap` aborta la transacción) y vacían las tablas antes de cada una. Cada clase concreta lleva `@RequiresPostgres`; **sin servidor PostgreSQL las pruebas se omiten**, no fallan. No sustituir PostgreSQL por H2.
- **`api-rest`:** `@WebMvcTest` por controlador con los casos de uso simulados (`@MockitoBean`) y la **seguridad real** (`@SecurityImport` trae `SecurityConfig`): 401/403, CSRF, sesión, `ApiExceptionHandler` → `ProblemDetail` con su `code` y validación de peticiones. Las reglas de negocio no se prueban aquí, sino en el dominio.
- Probar el backend sin pisar el JAR en marcha: `cd backend && mvn -o -pl persistence-postgres,api-rest -am test` (nunca `verify`/`package` de `bootstrap` mientras el backend de desarrollo corre desde `bootstrap/target/spabila.jar`).
- Cada regla de negocio nueva lleva test en el dominio; cada bug corregido, un test que lo reproduzca.
- No añadir Testcontainers sin pedirlo.

### Frontend

- Las reglas de arquitectura del frontend están en «Estructura hexagonal del frontend».
- TypeScript estricto (`tsc -b` debe pasar), React 18 y Vite 6. Sin `any` salvo justificación; `unknown` más un estrechamiento de tipo en los bordes (respuestas HTTP).
- Tipos inmutables en el dominio: `readonly`, `ReadonlyArray`, `as const`; los cambios devuelven un objeto nuevo, como en el backend.
- Las llamadas HTTP solo salen de `adapters/out/http-api`; los componentes no usan `fetch` directamente.
- Componentes funcionales con hooks. Estado local con `useState`/`useReducer`; no añadir librerías de estado, de rutas o de formularios sin pedirlo.
- Efectos con limpieza (`AbortController` en las peticiones al desmontar o cambiar de parámetros); sin `useEffect` para derivar datos que se pueden calcular en el render.
- Tests: Vitest (`npm test`) para `domain` y `application`, sin DOM y con reloj fijo (`now` como parámetro); los adaptadores HTTP con un `HttpClient` simulado. Misma disciplina que en el backend: cada regla nueva y cada bug llevan test.
- **Accesibilidad WCAG 2.1 AA:** etiquetas en todos los campos, foco visible, enlace «Saltar al contenido», pestañas con flechas, foco y título al cambiar de pantalla, `role="alert"/"status"` en mensajes, contraste suficiente, sin scroll horizontal a 320 px, horas en pasos de 30 minutos. No empeorarlo.
- Mobile-first. Textos de la interfaz en español.
- Las reservas de otras personas muestran tramo, nombre, motivo, color y emoji, nunca el correo (también en la UI).

### Seguridad y datos

- Contraseñas solo con BCrypt a través de `PasswordHasherPort`; nunca en logs ni en respuestas.
- Secretos y credenciales por variables de entorno (`SPABILA_*`); `deployment/.env` está en `.gitignore` y **no se versiona**. No poner valores reales en `.env.example`.
- La base de datos no publica puertos en producción.
- **Captcha en el registro** (Cloudflare Turnstile; `CaptchaPort` en `domain.user.port.out`, adaptador `captcha-turnstile`, `RegisterUserService`): `POST /api/auth/register` lleva `captchaToken` y, si el captcha está activado, lo verifica el servidor contra `siteverify` **antes** de tocar la base de datos o gastar BCrypt (`CAPTCHA_FAILED`, 422; falla cerrado si Cloudflare no responde). Se activa solo con `SPABILA_TURNSTILE_SITE_KEY` (pública) **y** `SPABILA_TURNSTILE_SECRET` (secreta, solo en `deployment/.env`, nunca en el repositorio ni en el chat); sin ellas no se pide. La clave pública llega al frontend por `GET /api/auth/captcha` (`{enabled, siteKey}`, público), así que no hace falta recompilar para cambiarla. Frontend: `getCaptchaConfig`, `useCaptchaConfig`, `TurnstileWidget` (token de un solo uso: se monta un widget nuevo tras cada intento). El login todavía no lleva captcha. La CSP del Caddyfile permite `challenges.cloudflare.com`. Si cambia, actualizar `Privacy.tsx`.
- **Aplicación instalable (PWA)** en móvil y escritorio: `frontend/public/manifest.webmanifest` (standalone, tema `#102D50`), iconos en `public/icons/` (estándar, `maskable` e iOS, generados desde `brand/spabila-icono-app.svg`), `public/sw.js` (service worker mínimo: guarda solo el HTML y `/assets/*`, **nunca** `/api` ni peticiones que no sean GET de este origen; las reservas son siempre datos en vivo) y `registerServiceWorker` (solo en producción). Exige HTTPS. Caddy sirve `/assets/*` con caché larga e inmutable y el resto con `no-cache`. `pwa.test.ts` vigila el manifiesto, los iconos y que el service worker no toque la API. Si cambia el icono o el color de tema, regenerar los PNG y actualizar `theme-color` y el manifiesto a la vez.
- **Sesión**: cookie `HttpOnly`, `SameSite=Lax` y `Secure` (`SPABILA_COOKIE_SECURE`; `compose.yaml` la activa por defecto, el desarrollo por `http://localhost` no). Caduca a las **2 h de inactividad** (`server.servlet.session.timeout`) y a las **12 h desde el acceso** aunque se use (`ActiveUserFilter.MAX_SESSION_AGE`, con `SessionKeys.LOGIN_AT`). Cambiar la contraseña por uno mismo (`ChangePassword`, `UserPort.updatePasswordHash(id, hash, at)`) fija `credentials_reset_at` y cierra las **demás** sesiones de la cuenta; `PUT /api/profile/password` renueva `LOGIN_AT` de la sesión actual para que esa siga. Un restablecimiento por el superadministrador cierra todas.
- Cabeceras de seguridad en `deployment/Caddyfile` (CSP estricta sin scripts en línea, HSTS, `nosniff`, `frame-ancestors 'none'`, `Referrer-Policy`, `Permissions-Policy`). Si la SPA necesita un recurso externo (CDN, fuente, script en línea), hay que ampliar la CSP a propósito: no se relaja por defecto.
- Las copias de seguridad (`deployment/backup/`) conservan 14 días: coincide con la política de privacidad (`frontend/src/adapters/in/ui/pages/Privacy.tsx`). Si cambia una, cambiar la otra.

### Estilo y commits

- Commits en español, en imperativo y descriptivos. Un commit por paso lógico.
- El repositorio todavía no es un repositorio Git: el proyecto remoto aún no está creado. No ejecutar `git init` ni crear commits hasta que lo pida; entonces, configurar antes el autor de los commits.
- **No hacer push sin permiso.** Nunca `--force` ni reescribir historial publicado sin confirmación explícita.
- No dejar código muerto, `TODO` sin dueño ni código comentado.

## Forma de trabajar

- Antes de tocar nada, leer el módulo afectado y **seguir las convenciones que ya hay**: nombres, paquetes y estilo.
- Cambios pequeños y verificables. Terminar cada tarea con `mvn verify` (backend) y/o `npm run build`, `npm run lint` y `npm test` (frontend) en verde, y decir qué se comprobó y qué no.
- Si una petición obliga a romper una regla de arquitectura, **avisar y proponer la alternativa** antes de implementarla.
- Si cambia la estructura, los comandos, las versiones o el alcance del MVP, actualizar este documento y el `README.md` en el mismo cambio.
- No inventar versiones de dependencias: si no se resuelve, preguntar.
