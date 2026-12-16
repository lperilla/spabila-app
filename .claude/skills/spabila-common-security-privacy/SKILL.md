---
name: spabila-common-security-privacy
description: Seguridad y privacidad en spabila: autenticación, sesión y CSRF, BCrypt, secretos, datos visibles a otros usuarios y política de privacidad. Úsala al tocar login, filtros de seguridad, permisos, proyecciones del calendario, fotos, logs o Privacy.tsx.
---

# Seguridad y privacidad en spabila

## Seguridad
- Autenticación, CSRF (cookie) y roles en `api-rest` (`SecurityConfig`). La autorización de **negocio** («solo el dueño cancela», «usuario activo») es regla de dominio/aplicación.
- Contraseñas solo con BCrypt vía `PasswordHasherPort`; nunca en logs ni respuestas (la temporal de un reset solo viaja en esa respuesta con `Cache-Control: no-store`).
- Con `must_change_password`, `ActiveUserFilter` solo permite `/api/auth/me`, cerrar sesión y `PUT /api/profile/password` (403 `PASSWORD_CHANGE_REQUIRED`) y cierra las sesiones anteriores a `credentials_reset_at`.
- Imágenes: solo JPEG, PNG o WebP detectados por contenido, ≤ 512 KB; sin SVG.
- Secretos por variables `SPABILA_*`; `deployment/.env` no se versiona; sin valores reales en `.env.example`. La base de datos no publica puertos en producción.

## Privacidad por diseño
- Reservas ajenas: tramo, nombre, motivo, color y emoji, **nunca** el correo (tipo de dominio sin ese campo, también en el frontend).
- Foto de perfil: solo dueño y administradores. Lectura pública solo de `GET /api/site` y `/api/site/logo`.
- El motivo de la reserva solo va al dueño **en los correos**; los logs no llevan correos ni contenido.
- Copias de seguridad: 14 días, coherente con `frontend/src/adapters/in/ui/pages/Privacy.tsx`.

## Cuándo actualizar `Privacy.tsx`
Al cambiar: correos enviados, foto de perfil, identidad del sitio, eliminación o restablecimiento de cuentas, o la retención de copias.

## Antes de cerrar un cambio sensible
¿Qué ve otro usuario? ¿Qué queda en logs? ¿Qué endpoint nuevo exige sesión y rol?
