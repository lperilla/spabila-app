package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.Location;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import java.time.ZoneId;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Base de las pruebas (cada clase concreta lleva {@link RequiresPostgres}) de adaptadores. No son transaccionales: una violación de la restricción de exclusión
 * aborta la transacción en PostgreSQL, así que cada prueba parte de tablas vacías y los adaptadores
 * abren sus propias transacciones, como en producción.
 */
abstract class PostgresTestSupport {

    @Autowired
    DataSource dataSource;

    @Autowired
    PostgresUserAdapter users;

    @Autowired
    PostgresUserPhotoAdapter photos;

    @Autowired
    PostgresLoginAttemptAdapter loginAttempts;

    @Autowired
    PostgresSiteAdapter site;

    @Autowired
    PostgresSiteLogoAdapter siteLogos;

    @Autowired
    PostgresLocationAdapter locations;

    @Autowired
    PostgresSpaceAdapter spaces;

    @BeforeEach
    void cleanDatabase() throws Exception {
        try (var c = dataSource.getConnection()) {
            TestDatabase.clean(c);
        }
    }

    User newUser(String email) {
        return users.create(new User(null, email, "Persona " + email, Role.USER, UserStatus.ACTIVE), "hash");
    }

    Location newLocation() {
        return locations.save(new Location(null, "Sede", "Descripción", "Calle 1", ZoneId.of("Europe/Madrid"), true));
    }

    Space newSpace(long locationId, String name) {
        return spaces.save(new Space(null, locationId, name, null, 4, true, 15));
    }
}
