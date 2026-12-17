---
name: spabila-front-accessibility-ux
description: Accesibilidad WCAG 2.1 AA, diseño mobile-first e identidad visual de spabila. Úsala al crear o modificar pantallas, formularios, componentes, colores, logos o textos de la interfaz.
---

# Accesibilidad y UX de spabila

## Accesibilidad (WCAG 2.1 AA, no empeorarla)
- Etiqueta en todos los campos; foco visible; enlace «Saltar al contenido».
- Pestañas con flechas; foco y título al cambiar de pantalla.
- `role="alert"` / `role="status"` en mensajes.
- Contraste suficiente; sin scroll horizontal a 320 px.
- Horas en pasos de 30 minutos (`SLOT_MINUTES`).

## Diseño
- Mobile-first: las tablas pasan a tarjetas en móvil (`BookingsTable`).
- Textos de interfaz en español. Tailwind 4 y `lucide-react`; usar `kit/` y `components/` existentes antes de crear otros.

## Identidad visual
- Colores: azul profundo `#102D50` (`brand-600`), turquesa `#16B8B5` (`accent-*`), gris oscuro `#343D48`, blanco.
- **El turquesa no lleva texto blanco** (no llega a 4,5:1): va en el logo, fondos suaves o con texto oscuro.
- Logo: componentes `Logo`/`LogoMark`; nombre «spabila» en minúsculas con `font-brand` (sin CDN). Activos en `frontend/public/brand/`; en el icono de app el segundo trazo es blanco.
- Cierres en ámbar con rayas en el calendario, distintos del horario habitual.
- El logo del sitio va **junto** al de spabila, nunca lo sustituye.
- Lema: «Tu espacio, tu momento.»
