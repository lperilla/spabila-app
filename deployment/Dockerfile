# Backend. Contexto de build: raíz del repositorio.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY backend/ backend/
RUN mvn -q -f backend/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre
RUN useradd --system --no-create-home spabila
USER spabila
COPY --from=build /src/backend/bootstrap/target/spabila.jar /app/spabila.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/spabila.jar"]
