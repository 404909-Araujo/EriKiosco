package org.example.erikiosco.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formato de montos para los mensajes que ve el usuario: $ 1.234,50 */
public final class Montos {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    private Montos() {
    }

    public static String formatear(BigDecimal monto) {
        NumberFormat formato = NumberFormat.getNumberInstance(ES_AR);
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$ " + formato.format(monto);
    }
}
