package com.spabila.persistence.postgres;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.boot.test.context.SpringBootTest;

/** Prueba contra la PostgreSQL de pruebas; se omite si no hay servidor. Va en cada clase concreta. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(classes = PersistenceTestApplication.class)
@EnabledIf("com.spabila.persistence.postgres.TestDatabase#prepare")
@interface RequiresPostgres {
}
