package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Genera contraseñas temporales que cumplen siempre {@link PasswordPolicy}. El generador de azar se inyecta
 * (en producción, uno criptográficamente seguro) para que los tests sean deterministas.
 */
public final class TemporaryPassword {

    public static final int LENGTH = 16;

    // Sin caracteres ambiguos (0/O, 1/l/I) porque se dicta o se copia a mano.
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SPECIAL = "!#$%&*+-=?@";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;
    private static final int MAX_ATTEMPTS = 50;

    private TemporaryPassword() {
    }

    public static String generate(RandomGenerator random, String email, String fullName) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = candidate(random);
            try {
                PasswordPolicy.validate(candidate, email, fullName);
                return candidate;
            } catch (RuleViolationException e) {
                // Casi imposible (p. ej. coincide con una palabra del nombre): se vuelve a sortear.
            }
        }
        throw new IllegalStateException("No se pudo generar una contraseña temporal válida");
    }

    private static String candidate(RandomGenerator random) {
        List<Character> chars = new ArrayList<>(LENGTH);
        chars.add(pick(random, UPPER));
        chars.add(pick(random, LOWER));
        chars.add(pick(random, DIGITS));
        chars.add(pick(random, SPECIAL));
        while (chars.size() < LENGTH) {
            chars.add(pick(random, ALL));
        }
        Collections.shuffle(chars, new java.util.Random(random.nextLong()));
        StringBuilder out = new StringBuilder(LENGTH);
        chars.forEach(out::append);
        return out.toString();
    }

    private static char pick(RandomGenerator random, String alphabet) {
        return alphabet.charAt(random.nextInt(alphabet.length()));
    }
}
