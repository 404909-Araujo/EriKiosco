package org.example.erikiosco.DTO;

import lombok.Data;
import org.example.erikiosco.entity.FormaPagoCompra;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Respuesta de una compra, con sus renglones. Para registrar una compra se usa {@link CompraRequestDto}. */
@Data
public class ComprasDto {
    private Long id;
    private LocalDateTime fecha;
    private BigDecimal total;
    private Long proveedorId;
    private String proveedorNombre;
    private Long usuarioId;
    private String usuarioNombre;
    private Boolean activo;
    /** Cómo se pagó la compra. */
    private FormaPagoCompra formaPago;
    private List<DetalleDto> items;
}
