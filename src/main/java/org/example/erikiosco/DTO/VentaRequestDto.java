package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.example.erikiosco.entity.MetodoPago;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos para registrar una venta. El precio y el total NO se reciben:
 * los calcula el servidor con el precio actual de cada producto. El usuario sale del token.
 */
@Data
public class VentaRequestDto {

    @NotNull
    private MetodoPago metodoPago;

    @NotEmpty(message = "La venta debe tener al menos un producto")
    @Valid
    private List<ItemVenta> items;

    @Data
    public static class ItemVenta {
        @NotNull
        private Long productoId;

        @NotNull
        @Positive
        private BigDecimal cantidad;
    }
}
