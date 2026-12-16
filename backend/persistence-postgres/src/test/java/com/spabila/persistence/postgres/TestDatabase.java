package com.spabila.persistence.postgres;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Base de datos de pruebas: una PostgreSQL real (nunca H2) y distinta de la de desarrollo.
 * Se recrea el esquema de {@code deployment/db/schema.sql} una vez por ejecución. Se niega a tocar
 * una base cuyo nombre no termine en {@code _test}.
 */
final class TestDatabase {

    private static final String URL = env("SPABILA_TEST_DB_URL", "jdbc:postgresql://localhost:5432/spabila_test");
    private static final String USER = env("SPABILA_TEST_DB_USER", "spabila");
    private static final String PASSWORD = env("SPABILA_TEST_DB_PASSWORD", "spabila");
    private static final Path SCHEMA = Path.of("..", "..", "deployment", "db", "schema.sql");

    private static Boolean available;

    private TestDatabase() {
    }

    /** Condición de {@code @EnabledIf}: sin PostgreSQL las pruebas se omiten en lugar de fallar. */
    static synchronized boolean prepare() {
        if (available == null) {
            available = tryPrepare();
        }
        return available;
    }

    private static boolean tryPrepare() {
        String db = URL.substring(URL.lastIndexOf('/') + 1);
        if (!db.endsWith("_test")) {
            throw new IllegalStateException("Por seguridad la base de pruebas debe terminar en _test: " + db);
        }
        String admin = URL.substring(0, URL.lastIndexOf('/') + 1) + "postgres";
        try {
            try (Connection c = DriverManager.getConnection(admin, USER, PASSWORD); Statement s = c.createStatement()) {
                boolean exists = s.executeQuery("SELECT 1 FROM pg_database WHERE datname = '" + db + "'").next();
                if (!exists) {
                    s.execute("CREATE DATABASE " + db);
                }
            }
            try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD); Statement s = c.createStatement()) {
                s.execute("DROP SCHEMA public CASCADE");
                s.execute("CREATE SCHEMA public");
                s.execute(Files.readString(SCHEMA));
            }
            return true;
        } catch (SQLException e) {
            System.err.println("PostgreSQL de pruebas no disponible, se omiten los tests de persistencia: " + e.getMessage());
            return false;
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo leer " + SCHEMA.toAbsolutePath(), e);
        }
    }

    /** Vacía todas las tablas y reinicia los identificadores. */
    static void clean(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("TRUNCATE booking, space, location_closure, location_opening_hours, location, app_user, notification_outbox, notification_settings, user_notification_preferences, site, site_logo, login_attempt "
                    + "RESTART IDENTITY CASCADE");
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
