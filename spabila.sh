#!/usr/bin/env bash
# spabila.sh: instala, arranca y para el entorno de DESARROLLO de spabila.
# Ejecuta "./spabila.sh help" para ver todos los comandos y opciones.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RUN_DIR="$ROOT/.run"
JAR="$ROOT/backend/bootstrap/target/spabila.jar"

# Configuración (se puede cambiar con variables de entorno al ejecutar el script).
BACKEND_PORT="${SPABILA_BACKEND_PORT:-8080}"
FRONTEND_PORT="${SPABILA_FRONTEND_PORT:-5173}"
ADMIN_EMAIL="${SPABILA_ADMIN_EMAIL:-admin@test.local}"
ADMIN_PASSWORD="${SPABILA_ADMIN_PASSWORD:-Dev-Spabila-2026!}"

if [ -t 1 ]; then B=$'\e[1m'; G=$'\e[32m'; Y=$'\e[33m'; R=$'\e[31m'; N=$'\e[0m'; else B=''; G=''; Y=''; R=''; N=''; fi
info() { printf '%s==>%s %s\n' "$G" "$N" "$*"; }
warn() { printf '%saviso:%s %s\n' "$Y" "$N" "$*" >&2; }
die()  { printf '%serror:%s %s\n' "$R" "$N" "$*" >&2; exit 1; }

# Motor de contenedores: Docker o Podman. Por defecto Docker si está instalado y, si no, Podman.
# Se fuerza con SPABILA_ENGINE=podman (o docker).
ENGINE="${SPABILA_ENGINE:-}"
if [ -z "$ENGINE" ]; then
  if command -v docker >/dev/null 2>&1; then ENGINE=docker
  elif command -v podman >/dev/null 2>&1; then ENGINE=podman
  else ENGINE=docker; fi
fi
case "$ENGINE" in
  docker) CE=(docker compose);;
  podman) if ! podman compose version >/dev/null 2>&1 && command -v podman-compose >/dev/null 2>&1; then CE=(podman-compose); else CE=(podman compose); fi;;
  *) die "SPABILA_ENGINE debe ser 'docker' o 'podman' (valor: $ENGINE).";;
esac
ENGINE_NAME="$(printf '%s' "${ENGINE:0:1}" | tr a-z A-Z)${ENGINE:1}"
COMPOSE=("${CE[@]}" -f "$ROOT/deployment/compose.dev.yaml")

usage() {
  cat <<EOF
${B}spabila.sh${N}: entorno de desarrollo de spabila (PostgreSQL + Mailpit en Docker o Podman, backend Java y frontend Vite).

${B}Uso:${N}  ./spabila.sh <comando> [opciones]

${B}Comandos${N}
  setup       Instala todo desde cero: comprueba requisitos, descarga las imágenes de contenedores,
              instala las dependencias del frontend, compila el backend y arranca la base de datos.
                --skip-tests   compila sin pasar los tests
                --start        arranca todo al terminar
  build       Recompila el backend (jar) y el frontend.   --skip-tests   sin tests
  start       Arranca todo: contenedores (PostgreSQL, Mailpit), backend y frontend.
                --no-frontend  no arranca el frontend
                --no-backend   no arranca el backend (solo contenedores y, si procede, frontend)
                --lan          el frontend acepta conexiones de otros PCs de la red (http://IP:5173); por defecto solo este PC
                --no-mail      no arranca Mailpit (los correos no se envían salvo que definas SPABILA_MAIL_HOST)
  stop        Para todo (la base de datos conserva sus datos).
                --apps         para solo backend y frontend y deja los contenedores en marcha
                --down         además elimina los contenedores (los datos se conservan)
  restart     stop + start (acepta las opciones de start).
  status      Muestra qué está en marcha y las direcciones.
  logs        Sigue los registros.  logs [backend|frontend|db|mailpit]   (por defecto: backend)
  reset       BORRA la base de datos y la recrea con el esquema y los datos iniciales; rearranca todo.
                -y, --yes      no pide confirmación
  test        Pasa los tests del backend (sin tocar el jar en marcha) y los del frontend (lint, tests, build).
  prod        PRODUCCIÓN (todo en contenedores: PostgreSQL, backend, Caddy con HTTPS y copias). Subcomandos:
                install        crea deployment/.env si falta (genera contraseñas) y levanta todo
                  --domain D       dominio o IP con la que se accederá (por defecto localhost)
                  --admin-email E  correo del administrador inicial
                  --public-url URL dirección pública usada en los correos
                  --mail-host H --mail-from F [--mail-port P --mail-user U --mail-password W]   correo SMTP (opcional)
                  --tunnel-token T usa Cloudflare Tunnel (HTTPS y dominio sin abrir puertos); --domain es el nombre público
                  --force          vuelve a crear .env aunque exista (guarda antes una copia .env.bak)
                  -y, --yes        no pregunta (usa los valores dados y los de por defecto)
                init           solo crea el .env (mismas opciones que install)
                up [--no-build]  arranca (reconstruye las imágenes salvo --no-build)
                stop             para (los datos se conservan)
                down             elimina los contenedores (los datos se conservan; nunca borra volúmenes)
                restart          stop + up
                status           estado de los servicios
                logs [servicio]  registros (db, backend, web, backup; por defecto backend)
                update           git pull --ff-only y up (reconstruye)
                backup           copia de la base de datos ahora (queda en deployment/backups/)
              Fichero de entorno distinto: SPABILA_ENV_FILE=/ruta/.env
  help        Muestra esta ayuda.

${B}Variables de entorno${N} (opcionales)
  SPABILA_ENGINE         motor de contenedores: docker o podman (por defecto docker si está instalado; si no, podman)
  SPABILA_ADMIN_EMAIL / SPABILA_ADMIN_PASSWORD   administrador inicial (por defecto admin@test.local / Dev-Spabila-2026!; solo desarrollo)
  SPABILA_BACKEND_PORT   puerto del backend (por defecto 8080)
  SPABILA_FRONTEND_PORT  puerto del frontend (por defecto 5173)
  SPABILA_MAIL_HOST, _PORT, _USER, _PASSWORD, _FROM, _STARTTLS, SPABILA_PUBLIC_URL
                         si defines SPABILA_MAIL_HOST se usa ese SMTP en lugar de Mailpit

${B}Ejemplos${N}
  ./spabila.sh setup --start        # primera vez: instala y arranca
  ./spabila.sh start                # día a día
  ./spabila.sh status
  ./spabila.sh stop
  ./spabila.sh reset -y             # base de datos limpia
  ./spabila.sh prod install --domain reservas.miiglesia.org --admin-email admin@miiglesia.org
  ./spabila.sh prod status
  SPABILA_ENGINE=podman ./spabila.sh setup --start   # con Podman en lugar de Docker
  SPABILA_MAIL_HOST=smtp.gmail.com SPABILA_MAIL_PORT=587 SPABILA_MAIL_USER=yo@gmail.com \\
    SPABILA_MAIL_PASSWORD=clave SPABILA_MAIL_FROM=yo@gmail.com ./spabila.sh restart --no-mail

Registros y PIDs en .run/ (no se versiona).
EOF
}

check_engine() {
  need "$ENGINE" "Instala $ENGINE_NAME (o define SPABILA_ENGINE=docker|podman)."
  "${CE[@]}" version >/dev/null 2>&1 || die "falta Compose para $ENGINE_NAME: ${CE[*]} no funciona (Podman: instala 'docker-compose' o 'podman-compose')."
  "$ENGINE" info >/dev/null 2>&1 || die "$ENGINE_NAME no responde: arranca el servicio (Docker: añade tu usuario al grupo 'docker'; Podman: 'systemctl --user enable --now podman.socket')."
}

need() { command -v "$1" >/dev/null 2>&1 || die "falta '$1'. $2"; }

check_requirements() {
  info "Comprobando requisitos"
  check_engine
  need java "Instala un JDK 17 o superior."
  need mvn "Instala Maven 3.9 o similar."
  need node "Instala Node.js 20 o superior."
  need npm "Viene con Node.js."
  local jv; jv="$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1)"
  [ "${jv:-0}" -ge 17 ] || die "se necesita Java 17 o superior (encontrado: ${jv:-desconocido})."
}

port_in_use() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }

pid_file() { echo "$RUN_DIR/$1.pid"; }
is_running() {
  local f; f="$(pid_file "$1")"
  [ -f "$f" ] && kill -0 "$(cat "$f")" 2>/dev/null
}

stop_app() { # stop_app nombre
  local f; f="$(pid_file "$1")"
  if is_running "$1"; then
    local pid; pid="$(cat "$f")"
    info "Parando $1 (PID $pid)"
    kill -- "-$pid" 2>/dev/null || kill "$pid" 2>/dev/null || true
    for _ in $(seq 1 20); do kill -0 "$pid" 2>/dev/null || break; sleep 0.5; done
    kill -0 "$pid" 2>/dev/null && kill -9 -- "-$pid" 2>/dev/null || true
  fi
  rm -f "$f"
}

wait_for() { # wait_for descripción intentos comando...
  local what=$1 tries=$2; shift 2
  for _ in $(seq 1 "$tries"); do "$@" >/dev/null 2>&1 && return 0; sleep 1; done
  die "$what no respondió a tiempo."
}

db_ready() { "${COMPOSE[@]}" exec -T db pg_isready -U spabila -d spabila; }

docker_up() { # docker_up con_mail
  info "Arrancando $ENGINE_NAME (PostgreSQL${1:+, Mailpit})"
  if [ -n "$1" ]; then "${COMPOSE[@]}" up -d; else "${COMPOSE[@]}" up -d db; fi
  wait_for "PostgreSQL" 60 db_ready
}

build_backend() { # build_backend skip_tests
  info "Compilando el backend${1:+ (sin tests)}"
  (cd "$ROOT/backend" && mvn -q ${1:+-DskipTests} package)
  [ -f "$JAR" ] || die "no se generó $JAR"
}

build_frontend() {
  info "Compilando el frontend"
  (cd "$ROOT/frontend" && npm run build >/dev/null)
}

start_backend() { # start_backend con_mail
  is_running backend && { warn "el backend ya está en marcha"; return; }
  [ -f "$JAR" ] || die "no existe $JAR. Ejecuta './spabila.sh setup' o './spabila.sh build'."
  port_in_use "$BACKEND_PORT" && die "el puerto $BACKEND_PORT ya está en uso (¿otro backend en marcha?)."
  mkdir -p "$RUN_DIR"
  local mail=()
  if [ -z "${SPABILA_MAIL_HOST:-}" ] && [ -n "$1" ]; then
    mail=(SPABILA_MAIL_HOST=localhost SPABILA_MAIL_PORT=1025 SPABILA_MAIL_STARTTLS=false
          SPABILA_MAIL_FROM=spabila@localhost SPABILA_PUBLIC_URL="http://localhost:$FRONTEND_PORT")
  fi
  info "Arrancando el backend en :$BACKEND_PORT"
  # El PID se escribe desde dentro de la propia sesión (setsid puede bifurcarse): así "stop" mata el proceso correcto.
  (cd "$ROOT/backend" && env SPABILA_ADMIN_EMAIL="$ADMIN_EMAIL" SPABILA_ADMIN_PASSWORD="$ADMIN_PASSWORD" \
      SERVER_PORT="$BACKEND_PORT" "${mail[@]}" \
      setsid bash -c 'echo $$ >"$1"; exec java -jar "$2"' _ "$(pid_file backend)" "$JAR" \
      >"$RUN_DIR/backend.log" 2>&1 </dev/null &) >/dev/null 2>&1 </dev/null
  sleep 1
  for _ in $(seq 1 90); do
    grep -q "Started \|APPLICATION FAILED" "$RUN_DIR/backend.log" 2>/dev/null && break
    is_running backend || break
    sleep 1
  done
  grep -q "Started " "$RUN_DIR/backend.log" 2>/dev/null || { tail -20 "$RUN_DIR/backend.log" >&2; die "el backend no arrancó (ver .run/backend.log)."; }
}

LAN=''
start_frontend() {
  is_running frontend && { warn "el frontend ya está en marcha"; return; }
  [ -d "$ROOT/frontend/node_modules" ] || die "faltan las dependencias del frontend. Ejecuta './spabila.sh setup'."
  port_in_use "$FRONTEND_PORT" && die "el puerto $FRONTEND_PORT ya está en uso."
  mkdir -p "$RUN_DIR"
  info "Arrancando el frontend en :$FRONTEND_PORT"
  (cd "$ROOT/frontend" && setsid bash -c 'echo $$ >"$1"; exec npm run dev -- --port "$2" --strictPort ${3:+--host 0.0.0.0}' _ "$(pid_file frontend)" "$FRONTEND_PORT" "$LAN" \
      >"$RUN_DIR/frontend.log" 2>&1 </dev/null &) >/dev/null 2>&1 </dev/null
  sleep 1
  wait_for "el frontend" 40 port_in_use "$FRONTEND_PORT"
}

cmd_setup() {
  local skip='' go=''
  for a in "$@"; do case $a in --skip-tests) skip=1;; --start) go=1;; *) die "opción desconocida: $a";; esac; done
  check_requirements
  info "Descargando las imágenes de contenedores"
  "${COMPOSE[@]}" pull
  info "Instalando las dependencias del frontend"
  (cd "$ROOT/frontend" && npm install)
  build_backend "$skip"
  docker_up 1
  info "Instalación terminada."
  if [ -n "$go" ]; then cmd_start; else echo "Arranca con: ./spabila.sh start"; fi
}

cmd_build() {
  local skip=''
  for a in "$@"; do case $a in --skip-tests) skip=1;; *) die "opción desconocida: $a";; esac; done
  need mvn "Instala Maven."; need npm "Instala Node.js."
  is_running backend && warn "el backend está en marcha: reinícialo para usar el jar nuevo (./spabila.sh restart)."
  build_backend "$skip"; build_frontend
}

cmd_start() {
  local fe=1 be=1 mail=1
  for a in "$@"; do case $a in
    --no-frontend) fe='';; --no-backend) be='';; --no-mail) mail='';; --lan) LAN=1;;
    *) die "opción desconocida: $a";; esac; done
  check_engine
  docker_up "$mail"
  [ -n "$be" ] && start_backend "$mail"
  [ -n "$fe" ] && start_frontend
  cmd_status
}

cmd_stop() {
  local apps='' down=''
  for a in "$@"; do case $a in --apps) apps=1;; --down) down=1;; *) die "opción desconocida: $a";; esac; done
  stop_app frontend
  stop_app backend
  if [ -z "$apps" ]; then
    if [ -n "$down" ]; then info "Eliminando contenedores (los datos se conservan)"; "${COMPOSE[@]}" down
    else info "Parando $ENGINE_NAME"; "${COMPOSE[@]}" stop; fi
  fi
  info "Parado."
}

cmd_restart() { cmd_stop; cmd_start "$@"; }

cmd_status() {
  s() { if "$@" >/dev/null 2>&1; then printf '%sen marcha%s' "$G" "$N"; else printf '%sparado%s' "$R" "$N"; fi; }
  echo "${B}Estado${N}"
  printf '  PostgreSQL  %s  (localhost:5432)\n' "$(s db_ready)"
  printf '  Mailpit     %s  (SMTP :1025, bandeja http://localhost:8025)\n' "$(s port_in_use 8025)"
  printf '  Backend     %s  (http://localhost:%s)\n' "$(s is_running backend)" "$BACKEND_PORT"
  printf '  Frontend    %s  (http://localhost:%s)\n' "$(s is_running frontend)" "$FRONTEND_PORT"
  if ss -ltn 2>/dev/null | grep -E ":$FRONTEND_PORT " | grep -qE '0\.0\.0\.0|\*|\[::\]'; then
    echo "  Desde otros PCs: http://$(hostname -I | awk '{print $1}'):$FRONTEND_PORT"
  fi
  echo "  Acceso inicial: $ADMIN_EMAIL / $ADMIN_PASSWORD (solo desarrollo)"
}

cmd_logs() {
  case "${1:-backend}" in
    backend|frontend) [ -f "$RUN_DIR/$1.log" ] || die "no hay registro de $1 (¿se ha arrancado?)"; tail -n 100 -f "$RUN_DIR/${1:-backend}.log";;
    db|mailpit) "${COMPOSE[@]}" logs -f --tail 100 "$1";;
    *) die "uso: logs [backend|frontend|db|mailpit]";;
  esac
}

cmd_reset() {
  local yes=''
  for a in "$@"; do case $a in -y|--yes) yes=1;; *) die "opción desconocida: $a";; esac; done
  if [ -z "$yes" ]; then
    read -r -p "Esto BORRA la base de datos de desarrollo. ¿Continuar? [s/N] " r
    [[ "$r" =~ ^[sSyY]$ ]] || { echo "Cancelado."; return; }
  fi
  stop_app frontend; stop_app backend
  info "Recreando la base de datos"
  "${COMPOSE[@]}" down -v
  cmd_start
}

cmd_test() {
  need mvn "Instala Maven."; need npm "Instala Node.js."
  info "Tests del backend (sin empaquetar: no pisa el jar en marcha)"
  (cd "$ROOT/backend" && mvn -o -pl application,api-rest,persistence-postgres,mail-smtp -am test) \
    || (cd "$ROOT/backend" && mvn -pl application,api-rest,persistence-postgres,mail-smtp -am test)
  info "Frontend: lint, tests y build"
  (cd "$ROOT/frontend" && npm run lint && npm test && npm run build)
}

# ---------------------------------------------------------------- producción
ENV_FILE="${SPABILA_ENV_FILE:-$ROOT/deployment/.env}"
prod_compose() {
  local profile=()
  # Con SPABILA_TUNNEL_TOKEN en el .env se activa el servicio cloudflared.
  if grep -q "^SPABILA_TUNNEL_TOKEN='[^']" "$ENV_FILE" 2>/dev/null; then profile=(--profile tunnel); fi
  "${CE[@]}" -f "$ROOT/deployment/compose.yaml" --env-file "$ENV_FILE" ${profile[@]+"${profile[@]}"} "$@"
}

rand_alnum() { LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c "$1" || true; }

ask() { # ask "pregunta" valor_por_defecto -> imprime la respuesta
  local r=''
  if [ -t 0 ] && [ -z "${PROD_YES:-}" ]; then read -r -p "$1 [$2]: " r; fi
  echo "${r:-$2}"
}

prod_init() {
  local domain=localhost admin='' public='' mhost='' mfrom='' mport=587 muser='' mpass='' force='' tunnel='' PROD_YES=''
  while [ $# -gt 0 ]; do case $1 in
    --domain) domain=$2; shift;; --admin-email) admin=$2; shift;; --public-url) public=$2; shift;;
    --mail-host) mhost=$2; shift;; --mail-from) mfrom=$2; shift;; --mail-port) mport=$2; shift;;
    --mail-user) muser=$2; shift;; --mail-password) mpass=$2; shift;; --tunnel-token) tunnel=$2; shift;;
    --force) force=1;; -y|--yes) PROD_YES=1;; *) die "opción desconocida: $1";; esac; shift; done
  if [ -f "$ENV_FILE" ] && [ -z "$force" ]; then info "Ya existe $ENV_FILE (se conserva; usa --force para recrearlo)"; return 0; fi
  if [ -f "$ENV_FILE" ]; then cp -p "$ENV_FILE" "$ENV_FILE.bak"; warn "copia del anterior en $ENV_FILE.bak"; fi
  domain="$(ask 'Dominio o IP de acceso' "$domain")"
  admin="$(ask 'Correo del administrador inicial' "${admin:-admin@$domain}")"
  [ -z "$public" ] && public="https://$domain"
  # Con túnel Caddy sirve HTTP interno (el HTTPS lo pone Cloudflare) y no publica puertos en la red local.
  local sitedomain="$domain"; [ -n "$tunnel" ] && sitedomain="http://$domain"
  local dbpass adminpass
  dbpass="$(rand_alnum 32)"; adminpass="$(rand_alnum 16)Aa7!"
  (
    umask 077
    {
      echo "SPABILA_DOMAIN='$sitedomain'"
      if [ -n "$tunnel" ]; then echo "SPABILA_TUNNEL_TOKEN='$tunnel'"; echo "SPABILA_BIND_ADDR='127.0.0.1'"; echo "SPABILA_HTTP_PORT="; echo "SPABILA_HTTPS_PORT="; fi
      echo "SPABILA_DB_PASSWORD='$dbpass'"
      echo "SPABILA_ADMIN_EMAIL='$admin'"
      echo "SPABILA_ADMIN_PASSWORD='$adminpass'"
      echo "SPABILA_PUBLIC_URL='$public'"
      if [ -n "$mhost" ] && [ -n "$mfrom" ]; then
        echo "SPABILA_MAIL_HOST='$mhost'"; echo "SPABILA_MAIL_PORT='$mport'"
        echo "SPABILA_MAIL_USER='$muser'"; echo "SPABILA_MAIL_PASSWORD='$mpass'"; echo "SPABILA_MAIL_FROM='$mfrom'"
      fi
    } >"$ENV_FILE"
  )
  chmod 600 "$ENV_FILE"
  info "Creado $ENV_FILE (permisos 600; no se versiona)"
  echo "  Administrador inicial: $admin"
  echo "  Contraseña generada:   $adminpass   (guárdala y cámbiala desde «Mi perfil»; también está en el .env)"
  if [ -z "$mhost" ]; then echo "  Correo: sin configurar (no se enviarán avisos). Añade SPABILA_MAIL_* al .env y ejecuta 'prod restart'."; fi
  return 0
}

prod_up() {
  local build=--build
  for a in "$@"; do case $a in --no-build) build='';; *) die "opción desconocida: $a";; esac; done
  [ -f "$ENV_FILE" ] || die "no existe $ENV_FILE. Ejecuta './spabila.sh prod install'."
  info "Arrancando producción (la primera vez tarda: construye las imágenes)"
  prod_compose up -d ${build:+$build}
  prod_compose ps
}

cmd_prod() {
  check_engine
  local sub="${1:-}"; [ $# -gt 0 ] && shift
  case "$sub" in
    install)
      if [ "$ENGINE" = podman ] && [ "$(id -u)" -ne 0 ] && [ "$(cat /proc/sys/net/ipv4/ip_unprivileged_port_start 2>/dev/null || echo 1024)" -gt 80 ]; then
        warn "Podman sin root no puede publicar los puertos 80/443. Ejecuta: sudo sysctl -w net.ipv4.ip_unprivileged_port_start=80 (y persístelo en /etc/sysctl.d/)."
      fi
      if { port_in_use 80 || port_in_use 443; } && ! prod_compose ps -q web 2>/dev/null | grep -q .; then
        warn "ya hay algo escuchando en el puerto 80 o 443: Caddy no podrá publicarlo."
      fi
      prod_init "$@"; prod_up
      info "Producción en marcha: https://$(grep -m1 '^SPABILA_DOMAIN=' "$ENV_FILE" | cut -d"'" -f2 | sed 's#^http://##')";;
    init) prod_init "$@";;
    up) prod_up "$@";;
    stop) info "Parando producción"; prod_compose stop;;
    down) info "Eliminando contenedores (los datos se conservan)"; prod_compose down;;
    restart) prod_compose stop; prod_up --no-build;;
    status) prod_compose ps;;
    logs) prod_compose logs -f --tail 100 "${1:-backend}";;
    update) info "Actualizando"; git -C "$ROOT" pull --ff-only; prod_up;;
    backup) prod_compose run --rm --no-deps backup once; ls -1t "$ROOT/deployment/backups" 2>/dev/null | head -3;;
    *) die "uso: prod install|init|up|stop|down|restart|status|logs|update|backup (ver './spabila.sh help')";;
  esac
}

main() {
  local cmd="${1:-help}"; [ $# -gt 0 ] && shift
  case "$cmd" in
    setup) cmd_setup "$@";; build) cmd_build "$@";; start) cmd_start "$@";; stop) cmd_stop "$@";;
    restart) cmd_restart "$@";; status) cmd_status;; logs) cmd_logs "$@";; reset) cmd_reset "$@";; test) cmd_test;; prod) cmd_prod "$@";;
    help|-h|--help) usage;;
    *) usage >&2; die "comando desconocido: $cmd";;
  esac
}
main "$@"
