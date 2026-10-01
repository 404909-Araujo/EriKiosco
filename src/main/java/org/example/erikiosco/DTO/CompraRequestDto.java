package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos para registrar una compra a un proveedor. El total lo calcula el servidor;
 * el precio unitario sí se recibe porque es el costo que cobró el proveedor.
 */
@Data
public class CompraRequestDto {

    @NotNull
    private Long proveedorId;

    @NotNull
    private Long usuarioId;

    @NotEmpty(message = "La compra debe tener al menos un producto")
    @Valid
    private List<Item> items;

    @Data
    public static class Item {
        @NotNull
        private Long productoId;

        @NotNull
        @Positive
        private BigDecimal cantidad;

        @NotNull
        @PositiveOrZero
        private BigDecimal precioUnitario;
    }
}
