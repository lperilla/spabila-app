package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;

/**
 * Emoji opcional de una reserva: exactamente un carácter percibido (grafema), de modo que admite secuencias
 * compuestas (familias con ZWJ, banderas, tonos de piel, variantes como ❤️ o 🛠️). No se comprueba que sea un
 * «emoji real» (la lista cambia con cada versión de Unicode): solo se rechazan los textos que claramente no lo son.
 */
public final class BookingEmoji {

    public static final int MAX_CHARS = 32;

    private static final int ZWJ = 0x200D;

    private BookingEmoji() {
    }

    /** Devuelve el emoji, {@code null} si no hay (vacío o nulo) y falla si no es un único carácter percibido. */
    public static String normalize(String emoji) {
        if (emoji == null || emoji.isBlank()) {
            return null;
        }
        if (emoji.length() > MAX_CHARS || hasForbiddenCharacters(emoji) || !isSingleCluster(emoji)
                || isPlainTextCharacter(emoji)) {
            throw invalid();
        }
        return emoji;
    }

    private static boolean hasForbiddenCharacters(String text) {
        return text.codePoints().anyMatch(cp -> Character.isISOControl(cp) || Character.isWhitespace(cp)
                || Character.isSpaceChar(cp));
    }

    /** Una letra o un signo ASCII suelto («a», «1», «#») es un carácter, no un emoji (el teclado «1️⃣» lleva más). */
    private static boolean isPlainTextCharacter(String text) {
        int first = text.codePointAt(0);
        boolean single = text.codePointCount(0, text.length()) == 1;
        return Character.isLetter(first) || (single && first < 0x80);
    }

    /**
     * Comprueba que el texto es un único grupo percibido: un carácter base con sus extensores (variantes, tonos de
     * piel, marca de teclado, etiquetas), unido o no con otros mediante ZWJ, o una bandera (dos indicadores
     * regionales). {@code BreakIterator} de Java 17 no segmenta secuencias con ZWJ ni banderas, de ahí esta versión.
     */
    private static boolean isSingleCluster(String text) {
        int[] cps = text.codePoints().toArray();
        int i = 0;
        if (isRegionalIndicator(cps[0])) {
            i = cps.length > 1 && isRegionalIndicator(cps[1]) ? 2 : 1;
        } else {
            i = 1;
        }
        while (i < cps.length) {
            if (cps[i] == ZWJ) {
                if (i + 1 >= cps.length) {
                    return false;
                }
                i += 2; // el ZWJ y el carácter que une
            } else if (isExtender(cps[i])) {
                i++;
            } else {
                return false;
            }
        }
        return true;
    }

    private static boolean isRegionalIndicator(int cp) {
        return cp >= 0x1F1E6 && cp <= 0x1F1FF;
    }

    private static boolean isExtender(int cp) {
        if (cp == 0xFE0E || cp == 0xFE0F || cp == 0x20E3 || (cp >= 0x1F3FB && cp <= 0x1F3FF)
                || (cp >= 0xE0020 && cp <= 0xE007F)) {
            return true;
        }
        int type = Character.getType(cp);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK;
    }

    private static RuleViolationException invalid() {
        return new RuleViolationException("INVALID_EMOJI", "El emoji de la reserva no es válido");
    }
}
