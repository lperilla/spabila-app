package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Política de contraseñas: de 10 a 72 caracteres, con al menos una mayúscula, una minúscula, un número y un
 * carácter especial; sin ser una contraseña muy común ni contener el correo o el nombre de la persona.
 * <p>
 * El tope de 72 es el límite de bcrypt, que trunca por <em>bytes</em> (UTF-8), no por caracteres.
 * La regla se replica en el frontend (<code>domain/user/passwordPolicy.ts</code>) como ayuda en el formulario;
 * la autoridad es esta clase. Si cambia una, hay que cambiar la otra.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_BYTES = 72;

    /** Longitud mínima de un trozo del correo o del nombre para considerarlo dato personal. */
    private static final int MIN_PERSONAL_PIECE = 4;

    /** Contraseñas y raíces muy comunes, ya sin tildes ni signos. Una raíz también se rechaza con cifras detrás. */
    private static final Set<String> COMMON = Set.of(
            "password", "passw0rd", "contrasena", "contrasenia", "clave", "secreto", "secret",
            "qwerty", "qwertyuiop", "qwertyuiopasdf", "asdfghjkl", "zxcvbnm", "azerty",
            "abcdefghij", "abcdefgh", "abc", "admin", "administrador", "administrator", "root",
            "welcome", "bienvenido", "letmein", "iloveyou", "teamo", "tequiero", "monkey", "dragon",
            "football", "futbol", "master", "login", "usuario", "user", "test", "prueba",
            "spabila", "reservas", "reserva", "sala", "oficina", "madrid", "barcelona",
            "1234567890", "123456789", "12345678", "0123456789", "1q2w3e4r", "1qaz2wsx");

    private PasswordPolicy() {
    }

    /**
     * Comprueba la contraseña.
     *
     * @param email    correo de la persona (puede ser {@code null})
     * @param fullName nombre de la persona (puede ser {@code null})
     * @throws RuleViolationException con el código {@code PASSWORD_TOO_SHORT}, {@code PASSWORD_TOO_LONG},
     *                                {@code PASSWORD_WEAK}, {@code PASSWORD_TOO_COMMON} o
     *                                {@code PASSWORD_CONTAINS_PERSONAL_DATA}
     */
    public static void validate(String password, String email, String fullName) {
        if (password == null || password.codePointCount(0, password.length()) < MIN_LENGTH) {
            throw new RuleViolationException("PASSWORD_TOO_SHORT",
                    "La contraseña debe tener al menos " + MIN_LENGTH + " caracteres");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new RuleViolationException("PASSWORD_TOO_LONG",
                    "La contraseña es demasiado larga (máximo " + MAX_BYTES + " bytes; las tildes y símbolos ocupan más de uno)");
        }
        List<String> missing = missingKinds(password);
        if (!missing.isEmpty()) {
            throw new RuleViolationException("PASSWORD_WEAK",
                    "La contraseña debe incluir " + String.join(", ", missing));
        }
        String simple = simplify(password);
        if (COMMON.contains(simple) || COMMON.contains(stripTrailingDigits(simple))) {
            throw new RuleViolationException("PASSWORD_TOO_COMMON", "Esa contraseña es demasiado común");
        }
        if (containsPersonalData(simple, email, fullName)) {
            throw new RuleViolationException("PASSWORD_CONTAINS_PERSONAL_DATA",
                    "La contraseña no puede contener tu correo ni tu nombre");
        }
    }

    private static List<String> missingKinds(String password) {
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (int i = 0; i < password.length(); ) {
            int cp = password.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isUpperCase(cp)) {
                upper = true;
            } else if (Character.isLowerCase(cp)) {
                lower = true;
            } else if (Character.isDigit(cp)) {
                digit = true;
            } else if (!Character.isLetter(cp) && !Character.isWhitespace(cp)) {
                special = true;
            }
        }
        List<String> missing = new ArrayList<>();
        if (!upper) {
            missing.add("una mayúscula");
        }
        if (!lower) {
            missing.add("una minúscula");
        }
        if (!digit) {
            missing.add("un número");
        }
        if (!special) {
            missing.add("un carácter especial");
        }
        return missing;
    }

    private static boolean containsPersonalData(String simplePassword, String email, String fullName) {
        List<String> pieces = new ArrayList<>();
        if (email != null) {
            int at = email.indexOf('@');
            pieces.add(simplify(at >= 0 ? email.substring(0, at) : email));
        }
        if (fullName != null) {
            for (String word : fullName.trim().split("\\s+")) {
                pieces.add(simplify(word));
            }
        }
        return pieces.stream().anyMatch(p -> p.length() >= MIN_PERSONAL_PIECE && simplePassword.contains(p));
    }

    /** Minúsculas, sin tildes y solo letras y cifras: así «Contraseña-1» y «contrasena1» son lo mismo. */
    private static String simplify(String text) {
        String decomposed = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(decomposed.length());
        for (int i = 0; i < decomposed.length(); ) {
            int cp = decomposed.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.getType(cp) != Character.NON_SPACING_MARK && Character.isLetterOrDigit(cp)) {
                sb.appendCodePoint(cp);
            }
        }
        return sb.toString();
    }

    private static String stripTrailingDigits(String text) {
        int end = text.length();
        while (end > 0 && Character.isDigit(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }
}
