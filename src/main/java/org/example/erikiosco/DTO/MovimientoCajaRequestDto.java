package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.example.erikiosco.entity.TipoMovimiento;

import java.math.BigDecimal;

/** Registrar un ingreso o egreso de efectivo en la caja abierta. */
@Data
public class MovimientoCajaRequestDto {
    @NotNull
    private TipoMovimiento tipo;

    @NotNull
    @Positive
    private BigDecimal monto;

    @NotBlank
    @Size(max = 120)
    private String motivo;
}
