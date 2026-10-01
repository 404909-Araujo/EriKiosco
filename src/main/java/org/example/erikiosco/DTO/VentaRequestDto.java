package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos para registrar una venta. El precio y el total NO se reciben:
 * los calcula el servidor con el precio actual de cada producto.
 */
@Data
public class VentaRequestDto {

    @NotBlank
    @Size(max = 50)
    private String metodoPago;

    @NotNull
    private Long usuarioId;

    @NotEmpty(message = "La venta debe tener al menos un producto")
    @Valid
    private List<Item> items;

    @Data
    public static class Item {
        @NotNull
        private Long productoId;

        @NotNull
        @Positive
        private BigDecimal cantidad;
    }
}
