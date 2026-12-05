package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyTest {

    private static final String EMAIL = "luis.perilla@correo.es";
    private static final String NAME = "Luis Perilla";

    private static String codeOf(String password) {
        return assertThrows(RuleViolationException.class, () -> PasswordPolicy.validate(password, EMAIL, NAME)).code();
    }

    @Test
    void acceptsAPasswordWithAllKinds() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Tr3n-Azul-Sol", EMAIL, NAME));
    }

    @Test
    void acceptsExactlyTheMinimumLength() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Abcdefg1!x", EMAIL, NAME));
    }

    @Test
    void acceptsAPassphraseWithSpaces() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Mi gato come 3 peces!", EMAIL, NAME));
    }

    @Test
    void acceptsAccentsAndNonAsciiLetters() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Ñandú-Verde-7", EMAIL, NAME));
    }

    @Test
    void rejectsNullAndShortPasswords() {
        assertEquals("PASSWORD_TOO_SHORT", codeOf(null));
        assertEquals("PASSWORD_TOO_SHORT", codeOf(""));
        assertEquals("PASSWORD_TOO_SHORT", codeOf("Abcdef1!x"));
    }

    @Test
    void rejectsMoreThan72Bytes() {
        assertEquals("PASSWORD_TOO_LONG", codeOf("Aa1!" + "x".repeat(69)));
        assertDoesNotThrow(() -> PasswordPolicy.validate("Aa1!" + "x".repeat(68), EMAIL, NAME));
    }

    @Test
    void countsBytesNotCharacters() {
        // 36 «ñ» son 72 bytes; con «Aa1!» delante superan el tope aunque tengan solo 40 caracteres.
        assertEquals("PASSWORD_TOO_LONG", codeOf("Aa1!" + "ñ".repeat(36)));
    }

    @Test
    void requiresAnUppercaseLetter() {
        assertEquals("PASSWORD_WEAK", codeOf("tr3n-azul-sol"));
    }

    @Test
    void requiresALowercaseLetter() {
        assertEquals("PASSWORD_WEAK", codeOf("TR3N-AZUL-SOL"));
    }

    @Test
    void requiresADigit() {
        assertEquals("PASSWORD_WEAK", codeOf("Tren-Azul-Sol"));
    }

    @Test
    void requiresASpecialCharacter() {
        assertEquals("PASSWORD_WEAK", codeOf("Tr3nAzulSol9"));
    }

    @Test
    void spacesAreNotSpecialCharacters() {
        assertEquals("PASSWORD_WEAK", codeOf("Tren azul sol 3"));
    }

    @Test
    void theMessageListsEveryMissingKind() {
        var ex = assertThrows(RuleViolationException.class,
                () -> PasswordPolicy.validate("abcdefghijkl", EMAIL, NAME));
        assertEquals("La contraseña debe incluir una mayúscula, un número, un carácter especial", ex.getMessage());
    }

    @Test
    void rejectsCommonPasswordsEvenWithDecorations() {
        assertEquals("PASSWORD_TOO_COMMON", codeOf("Password1!"));
        assertEquals("PASSWORD_TOO_COMMON", codeOf("Password-123"));
        assertEquals("PASSWORD_TOO_COMMON", codeOf("Contraseña_2024"));
        assertEquals("PASSWORD_TOO_COMMON", codeOf("Qwerty123!!"));
        assertEquals("PASSWORD_TOO_COMMON", codeOf("Spabila-2026"));
    }

    @Test
    void rejectsTheEmailLocalPart() {
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA", codeOf("Luis.Perilla#99"));
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA", codeOf("xx-LUIS.PERILLA-9"));
    }

    @Test
    void rejectsEachNameWordWithAtLeastFourLetters() {
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA", codeOf("Perilla-2024-x"));
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA", codeOf("mi-LUIS-es-7-ok"));
    }

    @Test
    void ignoresAccentsWhenLookingForPersonalData() {
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA",
                assertThrows(RuleViolationException.class,
                        () -> PasswordPolicy.validate("Perillá-2024-x", "a@b.es", "Luis Perilla")).code());
    }

    @Test
    void shortNamePiecesAreNotPersonalData() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Ana-Verde-Sol-7", "ana@correo.es", "Ana"));
        assertDoesNotThrow(() -> PasswordPolicy.validate("De-la-Luz-Azul-7", "x@correo.es", "Mari de la Cruz"));
    }

    @Test
    void worksWithoutEmailOrName() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Tr3n-Azul-Sol", null, null));
    }
}
