package org.example.erikiosco.DTO;

import lombok.Data;

import java.math.BigDecimal;

/** Un renglón de una venta o compra, tal como lo devuelve la API. */
@Data
public class DetalleDto {
    private Long productoId;
    private String productoNombre;
    private BigDecimal cantidad;
    /** Si el renglón se vendió/Compró por caja, cuántas unidades traía (null = por unidad). */
    private Integer unidadesPorCaja;
    private BigDecimal precioUnitario;
    private BigDecimal subtotal;
    /** Solo en ventas: la promoción de la que formó parte este renglón (null si se vendió suelto). */
    private Long promocionId;
    private String promocionNombre;
}
