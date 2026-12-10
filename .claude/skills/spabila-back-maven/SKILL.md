---
name: spabila-back-maven
description: Estructura Maven multimódulo de spabila: POM padre, dependencias entre módulos, alta de un módulo nuevo y comandos de build. Úsala al tocar un pom.xml, crear un módulo o ejecutar mvn.
---

# Maven en spabila

## Estructura
`backend/pom.xml` = `com.spabila:spabila-parent` (agregador y padre). Módulos: `domain`, `application`, `api-rest`, `persistence-postgres`, `password-bcrypt`, `mail-smtp`, `bootstrap`. Sin Maven Wrapper por ahora (`mvn`).

- `artifactId` = `spabila-<módulo>`; el directorio no lleva prefijo.
- Todos heredan del padre; las dependencias entre módulos se declaran en su `dependencyManagement` con `${project.version}`.
- Solo `bootstrap` produce el JAR (`bootstrap/target/spabila.jar`) y usa `spring-boot-maven-plugin`.

## Dependencias permitidas (las impone el POM)
- `domain`: ninguna de producción. `application` → `domain`.
- Cada adaptador → solo `domain` + su tecnología. Los adaptadores no dependen entre sí ni de `application`.
- `bootstrap` → todos.
- **No añadir dependencias a `domain`/`application` para «arreglar» un import**: si no compila, el diseño está mal.

## Versiones
- `spring-boot.version` (3.5.0) en el POM raíz, importada con `spring-boot-dependencies`. No fijar a mano versiones que Boot gestiona; en el padre solo plugins y artefactos `spabila-*`.
- No inventar versiones. Si no resuelve o hay duda, preguntar.
- `spring-boot-starter-test` y `spring-security-test` solo en los adaptadores.

## Módulo nuevo (`<capacidad>-<tecnología>`)
Alta en **tres sitios**: `<modules>` del padre, `dependencyManagement` del padre y dependencias de `bootstrap`.

## Comandos
```bash
cd backend && mvn verify                      # todo
cd backend && mvn -pl <módulo> -am verify     # un módulo y lo que necesita
cd backend && mvn -o -pl persistence-postgres,api-rest -am test   # con el backend dev en marcha
```
Con el JAR de desarrollo corriendo, **nunca** `verify`/`package` de `bootstrap` (deja peticiones colgadas): probar en otro puerto.
