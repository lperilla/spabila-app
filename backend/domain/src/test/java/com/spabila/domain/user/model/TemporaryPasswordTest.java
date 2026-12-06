package com.spabila.domain.user.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Random;
import org.junit.jupiter.api.Test;

class TemporaryPasswordTest {

    @Test
    void siempreCumpleLaPoliticaDeContrasenas() {
        Random random = new Random(42);
        for (int i = 0; i < 500; i++) {
            String password = TemporaryPassword.generate(random, "ana@example.com", "Ana García");

            assertEquals(TemporaryPassword.LENGTH, password.length());
            assertDoesNotThrow(() -> PasswordPolicy.validate(password, "ana@example.com", "Ana García"));
        }
    }

    @Test
    void conOtroAzarSaleOtraContrasena() {
        assertNotEquals(TemporaryPassword.generate(new Random(1), "a@a.es", "Ana"),
                TemporaryPassword.generate(new Random(2), "a@a.es", "Ana"));
    }
}
