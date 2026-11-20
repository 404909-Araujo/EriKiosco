package org.example.erikiosco.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NumeroDePlanillaTest {

    @ParameterizedTest(name = "\"{0}\" = {1}")
    @CsvSource(delimiter = '|', value = {
            "1500        | 1500.00",
            "1.500       | 1500.00",
            "1.234,50    | 1234.50",
            "1234,5      | 1234.50",
            "1,234.50    | 1234.50",
            "1234.50     | 1234.50",
            "$ 1.500     | 1500.00",
            "0,99        | 0.99",
            "12.5        | 12.50",
            "1.234.567   | 1234567.00",
    })
    void leeNumerosDePlanilla(String texto, String esperado) {
        assertThat(NumeroDePlanilla.leer(texto)).isEqualByComparingTo(esperado);
    }

    @Test
    void vacioEsNull_yTextoEsError() {
        assertThat(NumeroDePlanilla.leer("  ")).isNull();
        assertThatThrownBy(() -> NumeroDePlanilla.leer("doce")).isInstanceOf(IllegalArgumentException.class);
    }
}
