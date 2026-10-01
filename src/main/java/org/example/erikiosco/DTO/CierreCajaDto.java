package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CierreCajaDto {
    /** Efectivo que hay físicamente en la caja al cerrar. */
    @NotNull
    @PositiveOrZero
    private BigDecimal efectivoContado;

    @Size(max = 255)
    private String observaciones;
}
