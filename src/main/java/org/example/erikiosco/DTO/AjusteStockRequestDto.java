package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.example.erikiosco.entity.MotivoAjusteStock;

import java.math.BigDecimal;

/** Datos para descontar stock sin una venta. El valor se calcula con el costo del producto. */
@Data
public class AjusteStockRequestDto {

    @NotNull
    private Long productoId;

    @NotNull
    @Positive
    private BigDecimal cantidad;

    @NotNull
    private MotivoAjusteStock motivo;

    @Size(max = 200)
    private String detalle;
}
