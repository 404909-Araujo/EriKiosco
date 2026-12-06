package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.example.erikiosco.entity.FormaPagoCompra;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos para registrar una compra a un proveedor. El total lo calcula el servidor;
 * el precio unitario sí se recibe porque es el costo que cobró el proveedor. El usuario sale del token.
 */
@Data
public class CompraRequestDto {

    @NotNull
    private Long proveedorId;

    /** Cómo se pagó. Solo EFECTIVO_CAJA descuenta la plata de la caja abierta. */
    @NotNull
    private FormaPagoCompra formaPago;

    @NotEmpty(message = "La compra debe tener al menos un producto")
    @Valid
    private List<ItemCompra> items;

    @Data
    public static class ItemCompra {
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
