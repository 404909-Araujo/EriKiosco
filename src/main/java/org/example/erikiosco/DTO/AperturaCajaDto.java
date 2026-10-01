package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AperturaCajaDto {
    /** Efectivo con el que arranca la caja (cambio). */
    @NotNull
    @PositiveOrZero
    private BigDecimal montoInicial;
}
