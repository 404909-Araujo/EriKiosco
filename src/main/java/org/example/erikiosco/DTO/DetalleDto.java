package org.example.erikiosco.DTO;

import lombok.Data;

import java.math.BigDecimal;

/** Un renglón de una venta o compra, tal como lo devuelve la API. */
@Data
public class DetalleDto {
    private Long productoId;
    private String productoNombre;
    private BigDecimal cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal subtotal;
}
