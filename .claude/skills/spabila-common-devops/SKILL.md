---
name: spabila-common-devops
description: Despliegue y operación de spabila: Docker Compose, compatibilidad Docker/Podman, Caddy, spabila.sh, copias de seguridad y convenciones de Git. Úsala al tocar deployment/, spabila.sh, Dockerfiles, Compose o al hacer commits.
---

# DevOps de spabila

## Contenedores
- `deployment/`: `schema.sql`, `seed.sql`, Dockerfiles, `Caddyfile`, `compose*.yaml`, backups.
- Deben valer para **Docker y Podman**: imágenes `docker.io/...` completas y montajes `:z`.
- Caddy como proxy con HTTPS. La base de datos no publica puertos en producción.
- Desarrollo: `docker compose -f deployment/compose.dev.yaml up -d`; recrear la base con `down -v`.

## `./spabila.sh`
`setup`, `build`, `start`, `stop`, `restart`, `status`, `logs`, `reset`, `test` y `prod install|up|stop|down|restart|status|logs|update|backup`. `SPABILA_ENGINE=podman` para Podman. Si cambian comandos, actualizar `README.md` y `CLAUDE.md` en el mismo cambio.

## Copias y secretos
- Copias en `deployment/backup/`, 14 días (coincide con `Privacy.tsx`: cambiar ambos a la vez).
- Secretos en `deployment/.env` (no versionado), variables `SPABILA_*`; `.env.example` sin valores reales.

## Git
- Commits en español, imperativo, un commit por paso lógico, **sin referencias a IA ni coautores** (regla del usuario para este proyecto).
- No hacer push sin permiso; nunca `--force` ni reescribir historial publicado sin confirmación.
- No dejar código muerto ni `TODO` sin dueño.
