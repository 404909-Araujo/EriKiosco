package org.example.erikiosco.DTO;

import lombok.Data;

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
    /** Si se pagó con el efectivo de la caja. */
    private boolean pagadaConCaja;
    private List<DetalleDto> items;
}
