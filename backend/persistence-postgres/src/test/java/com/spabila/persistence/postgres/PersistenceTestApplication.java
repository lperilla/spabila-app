package com.spabila.persistence.postgres;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Contexto mínimo para probar los adaptadores: solo escanea este paquete y aporta el reloj fijo que pide la configuración. */
@SpringBootApplication
class PersistenceTestApplication {

    static final Instant NOW = Instant.parse("2030-01-01T10:00:00Z");

    @Bean
    Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }
}
