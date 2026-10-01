package org.example.erikiosco.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class VentasDto {
    private Long id;
    private LocalDateTime fecha;
    private Double total;
    private String metodoPago;
    private Boolean activo;
    private Long usuarioId;     // referencia al usuario que hizo la venta
}
