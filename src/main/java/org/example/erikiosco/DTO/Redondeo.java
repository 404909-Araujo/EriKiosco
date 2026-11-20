package org.example.erikiosco.DTO;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cómo se redondea un precio después de aplicarle un porcentaje.
 * Siempre redondea hacia arriba al múltiplo elegido (en el kiosco no se cobra $1437, se cobra $1440 o $1500).
 */
public enum Redondeo {
    NINGUNO(null),
    PESO(new BigDecimal("1")),
    DIEZ(new BigDecimal("10")),
    CINCUENTA(new BigDecimal("50")),
    CIEN(new BigDecimal("100"));

    private final BigDecimal multiplo;

    Redondeo(BigDecimal multiplo) {
        this.multiplo = multiplo;
    }

    public BigDecimal aplicar(BigDecimal valor) {
        if (multiplo == null) {
            return valor.setScale(2, RoundingMode.HALF_UP);
        }
        return valor.divide(multiplo, 0, RoundingMode.CEILING).multiply(multiplo).setScale(2, RoundingMode.UNNECESSARY);
    }
}
