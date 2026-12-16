# Prompt: color y emoji por reserva en el calendario de spabila

## Objetivo
Cada evento del calendario debe mostrar **horario, reservante y motivo** y poder personalizarse con un **color propio de la reserva** y un **emoji opcional** que la persona elige como «logo» representativo del evento. Debe ser responsive, accesible y compatible con las reservas existentes.

Respeta `CLAUDE.md` (arquitectura hexagonal, un caso de uso por operación, TypeScript estricto, lint de capas, accesibilidad WCAG 2.1 AA). Responde en español. **No hagas commits ni push.** No hace falta una fase de inspección general: el contexto está en este documento; lee solo los ficheros que vayas a tocar.

## Decisiones ya tomadas (no reabrir)
1. **El motivo es visible para todos.** Cambia la regla actual («las reservas ajenas nunca muestran el motivo»). Cualquier usuario autenticado ve emoji, horario, reservante y motivo de todas las reservas del calendario. **El correo sigue siendo privado.** Es un cambio de regla de negocio y de privacidad: ver «Cambio de privacidad» más abajo.
2. **Color de la reserva frente al color de la sala.** Hoy el color del evento lo da la sala (`spaceColor(id)` → clases `.c0`–`.c7` en `index.css`; no existe en el modelo ni en la base de datos). Se adopta la **opción B**: el **color de la reserva rellena el evento** y la **sala se sigue identificando con una franja o borde lateral** con el tono actual de la sala. Sin color de reserva, el evento se ve exactamente como ahora. Se conserva la distinción «tuya» (relleno sólido) frente a «ajena» (trazo discontinuo) y la leyenda de salas.
3. **Visibilidad.** Color y emoji los ve cualquier usuario que vea el evento (no son datos personales). Hay que actualizar `Privacy.tsx` para mencionarlo.
4. **Series recurrentes.** Al crear una serie, color y emoji se aplican a todas las ocurrencias. Editar una ocurrencia cambia solo esa y no la saca de la serie.
5. **Emoji.** Es opcional y solo decorativo: un único emoji elegido por la persona, sin categorías ni asociación automática con el motivo, el usuario o la sala.
6. **Color.** Es un **identificador de una paleta cerrada**, no un valor CSS libre (evita inyección de estilos y garantiza el contraste).

## Fuera de alcance
- Reglas de disponibilidad, solapes, horarios, cierres, permisos y conflictos.
- Correos e invitaciones `.ics` (no llevan color ni emoji).
- Categorías, colores o emojis automáticos, y rediseñar el calendario.
- Recurrencias nuevas ni ninguna de las cosas de «Fuera del MVP».

## Cambio de privacidad (el motivo pasa a ser público dentro de la app)
Afecta a estos puntos; trátalos como parte de la tarea:
- **Dominio y API**: `ListCalendarService` deja de anular `reason` en entradas ajenas; actualiza el Javadoc de `CalendarEntry`. El endpoint del calendario sigue exigiendo sesión (no es público). Revisa también cualquier otra proyección que oculte el motivo (agenda de sala) y decide con el mismo criterio.
- **Frontend**: el tipo de dominio de la entrada de calendario hoy **no tiene** campo de motivo para ajenas (regla 10 del frontend); añade `reason` y retira la condición `manageable && reason` en `Calendar.tsx` y `DayTimeline.tsx`.
- **Tests**: actualiza los que afirmaban que el motivo de reservas ajenas es `null`/ausente (`ListCalendarServiceTest`, `BookingControllerTest`, `HttpBookingAdapterTest`, e2e). Añade uno que afirme que el correo sigue sin aparecer.
- **Documentación**: `CLAUDE.md` (reglas de negocio centrales, regla 15 de arquitectura, regla 10 y la línea de «Frontend» sobre reservas de otras personas), la skill `spabila-common-security-privacy` si cita la regla, y `Privacy.tsx` (motivo, color y emoji visibles para todas las personas con sesión).
- **Correos**: sin cambios. «El motivo solo va al dueño» se refiere a las notificaciones y queda fuera de alcance.
- **Aviso en la UI**: en el campo de motivo del formulario, un texto de ayuda que diga que **lo verán todas las personas** que usen el calendario, para que nadie escriba datos sensibles sin saberlo.

## Modelo y contrato

### Datos
- `booking.color VARCHAR(16) NULL` y `booking.emoji VARCHAR(32) NULL`, ambos sin valor por defecto. Se añaden en `deployment/db/schema.sql` y en la nota de migración de `CLAUDE.md`:
  `ALTER TABLE booking ADD COLUMN color VARCHAR(16), ADD COLUMN emoji VARCHAR(32);`
- Reservas existentes: quedan en `NULL` y siguen funcionando. Sin migraciones destructivas.

### Paleta (identificadores permitidos)
Define en el dominio una lista cerrada, por ejemplo `BookingColor` (enum o constante) con 8–10 ids (p. ej. `rose`, `orange`, `amber`, `lime`, `emerald`, `teal`, `sky`, `indigo`, `violet`, `slate`). Se guarda el id. Frontend y backend deben coincidir: si cambia, cambiarla en `BookingColor.java` **y** en `domain/booking/bookingColor.ts`, como ya se hace con la política de contraseñas y la recurrencia.

### Validación (en el dominio, no en adaptadores)
- `color`: `null` o uno de los ids de la paleta. Si no, `RuleViolationException` con código `INVALID_COLOR` (422).
- `emoji`: `null` o exactamente **un grafema** (`java.text.BreakIterator.getCharacterInstance`), sin caracteres de control ni espacios, máximo 32 caracteres/16 puntos de código. Admite secuencias compuestas (ZWJ, variantes, banderas, tonos de piel). Si no, `INVALID_EMOJI` (422). No se intenta comprobar que «sea un emoji real»: es frágil.
- Normaliza cadena vacía a `null`.

### Semántica de actualización
`PUT /api/bookings/{id}` reemplaza el estado completo: **campo ausente o `null` = sin color/emoji**. Para no perderlos al editar otros campos, el frontend reenvía siempre los valores actuales. Documéntalo en el contrato. No se crea un endpoint nuevo.

### API (solo añadir campos, regla 14)
- `POST /api/bookings`, `POST /api/bookings/recurring` y `PUT /api/bookings/{id}` aceptan `color` y `emoji` opcionales.
- Calendario (`CalendarEntry`) devuelve `color`, `emoji` y `reason` para **todas** las entradas. `bookingId` sigue siendo `null` salvo que `manageable`, y el correo nunca se expone.
- `BookingSummary` (mis reservas y reservas próximas del administrador) también devuelve `color` y `emoji`.

## Secuencia de implementación (receta hexagonal)
1. **Dominio** (`backend/domain`): `BookingColor`, campos `color` y `emoji` en `Booking` (con constructores de compatibilidad, como se hizo con `seriesId`), validación en el constructor canónico, `reschedule` que los conserva o actualiza, `CalendarEntry` y `BookingSummary`, comandos `CreateBookingCommand`, `CreateRecurringBookingCommand`, `UpdateBookingCommand`. Tests de dominio: válidos, inválidos, emojis compuestos, normalización y conservación en `cancel`, `finish` y `extend`.
2. **Aplicación**: pasar los campos en `CreateBookingService`, `CreateRecurringBookingService` (todas las ocurrencias), `UpdateBookingService`, `ListCalendarService` y las búsquedas. Tests con Mockito.
3. **Persistencia**: `BookingEntity` (columnas y `toDomain`), `PostgresBookingAdapter`, `BookingSpecifications` si procede. `finish`/`extend`/`cancel` no deben borrar los campos. Test contra PostgreSQL real: round-trip, `NULL` histórico, emoji compuesto con ida y vuelta.
4. **API REST**: DTOs de petición y respuesta, `@Size` como primera barrera, traducción de `INVALID_COLOR` e `INVALID_EMOJI` en `ApiExceptionHandler`. Tests `@WebMvcTest`.
5. **Frontend dominio y adaptador**: tipos en `domain/booking/model.ts`, `bookingColor.ts` (paleta y validación), validación del emoji con `Intl.Segmenter` (un solo grafema), comandos y puerto, `dto.ts`, mapeo en `HttpBookingAdapter` en los dos sentidos. Tests de Vitest (mapeo exacto, privacidad: el motivo sigue ausente en reservas ajenas).
6. **UI**:
   - `BookingForm.tsx` (alta y edición, series incluidas): selector de color y selector de emoji, con vista previa del evento. Componentes de presentación nuevos en `components/` (`ColorPicker`, `EmojiPicker`) que reciben datos y callbacks por props.
   - `ColorPicker`: botones de radio en rejilla, cada muestra con nombre accesible (`aria-label`, p. ej. «Esmeralda»), opción «Sin color», objetivo táctil ≥ 44 px, marca de seleccionado con icono y no solo con color.
   - `EmojiPicker`: rejilla de botones con un repertorio razonable (🙏 ⛪ 📖 👥 🎉 🛠️ ☕ 🎵 ❤️ 📅 y similares), opción «Quitar», y un campo para pegar o escribir otro emoji usando la validación de un grafema. Sin librería externa. Navegable con teclado.
   - `Calendar.tsx` y `DayTimeline.tsx`: pintar el evento (ver más abajo), y propagar `color` y `emoji` a `MyBookings`, `BookingsTable` (emoji junto al motivo) y `AdminBookings`.
   - `index.css`: clases para cada id de paleta que definan relleno, borde y texto con contraste ≥ 4,5:1 sobre el relleno. Modo claro y oscuro, siguiendo lo que ya haga el proyecto.
7. **Privacidad**: actualizar `Privacy.tsx`.
8. **Documentación**: `CLAUDE.md` (sección de reservas, esquema y nota de migración) y `README.md` si menciona el modelo.

## Comportamiento del evento
- **Contenido y prioridad** cuando el espacio se reduce: emoji (si existe) → horario → reservante → motivo.
- **Densidad según el tamaño efectivo del evento** (alto y ancho del propio evento, no del viewport; usa container queries o la altura calculada del bloque): muy corto = emoji + horario en una línea; medio = + reservante; alto = + motivo en varias líneas con `line-clamp`. Sin emoji, no se deja hueco.
- **Truncado solo visual** con puntos suspensivos y `overflow-wrap`; los datos no se alteran.
- **Detalle completo siempre accesible**, incluso en eventos mínimos o solapados:
  - Escritorio: tooltip al pasar el cursor **y** al recibir foco, con emoji, reservante, horario completo y motivo íntegro. Posicionado para no salirse de pantalla ni cortarse por `overflow`.
  - Teclado: los eventos ya son focables; el detalle se muestra también con foco, y `Esc` lo cierra.
  - Táctil: pulsar el evento abre el **panel de detalle existente** (`selected`), que hoy ya muestra los datos; añadir en él emoji y color. La edición sigue siendo una acción explícita del panel (no se pulsa para editar directamente). Verifica que esto no rompe la selección actual.
- El color de la sala se mantiene como franja o borde lateral; el color de la reserva, como relleno. Tuya = sólido, ajena = discontinuo.
- El estado nunca se comunica solo por color (texto, icono o patrón).

## Pruebas y comprobaciones
- **Backend**: `cd backend && mvn -o -pl domain,application,persistence-postgres,api-rest -am test` (nunca `verify` de `bootstrap` mientras corra el jar de desarrollo).
- **Frontend**: `npm run lint`, `npm test`, `npm run build` en verde. Opcional: ampliar `booking.e2e` con color y emoji (solo contra una base de desarrollo).
- **Casos mínimos**: reserva histórica sin ambos; solo color; solo emoji; ambos; cambiar color; cambiar emoji; quitar ambos explícitamente; editar el motivo u horario sin perderlos; serie con color y emoji; emoji compuesto (👨‍👩‍👧, 🛠️, 🇪🇸); color o emoji inválidos; motivo largo; nombre largo; evento de 15 minutos; eventos solapados; reserva ajena con motivo visible y sin correo.
- **Manual (indícalo como pendiente si no lo puedes hacer)**: tooltip con hover y foco, detalle táctil, navegación por teclado, escritorio, tableta y móvil (320 px sin scroll horizontal), modos claro, oscuro y sistema, contraste de cada color de la paleta, recarga de página.

## Entregable final
1. Resumen de lo implementado y decisiones de diseño.
2. Lista de ficheros modificados y motivo.
3. Cambios de contrato y de esquema, y compatibilidad con datos anteriores (con el `ALTER TABLE`).
4. Pruebas ejecutadas con su resultado y comprobaciones manuales pendientes.
5. Riesgos o limitaciones reales, sin ocultar fallos.
6. Confirmación de que no se han hecho commits.

**No te limites a planificar: implementa, valida y entrega el resumen.**
