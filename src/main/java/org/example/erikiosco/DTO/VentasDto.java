package org.example.erikiosco.DTO;

import lombok.Data;
import org.example.erikiosco.entity.MetodoPago;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Respuesta de una venta, con sus renglones. Para registrar una venta se usa {@link VentaRequestDto}. */
@Data
public class VentasDto {
    private Long id;
    private LocalDateTime fecha;
    private BigDecimal total;
    private MetodoPago metodoPago;
    private Long cajaId;
    private Boolean activo;
    private Long usuarioId;     // referencia al usuario que hizo la venta
    private String usuarioNombre;
    private List<DetalleDto> items;
}
