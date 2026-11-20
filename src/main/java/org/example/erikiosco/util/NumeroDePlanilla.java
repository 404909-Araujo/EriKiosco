package org.example.erikiosco.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * Interpreta números escritos como en una planilla argentina o inglesa:
 * "1.234,50", "1234,5", "1,234.50", "1234.50", "$ 1.500" (el punto seguido de 3 cifras es separador de miles).
 */
public final class NumeroDePlanilla {

    private static final Pattern MILES_CON_PUNTO = Pattern.compile("\\d{1,3}(\\.\\d{3})+");

    private NumeroDePlanilla() {
    }

    /** null si viene vacío; IllegalArgumentException si no es un número. */
    public static BigDecimal leer(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String s = texto.trim().replace("$", "").replace(" ", "").replace(" ", "");
        int coma = s.lastIndexOf(',');
        int punto = s.lastIndexOf('.');
        if (coma >= 0 && punto >= 0) {
            // el último separador es el decimal
            s = coma > punto ? s.replace(".", "").replace(',', '.') : s.replace(",", "");
        } else if (coma >= 0) {
            s = s.replace(',', '.');
        } else if (punto >= 0 && MILES_CON_PUNTO.matcher(s).matches()) {
            s = s.replace(".", "");
        }
        try {
            return new BigDecimal(s).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + texto.trim() + "\" no es un número");
        }
    }
}
