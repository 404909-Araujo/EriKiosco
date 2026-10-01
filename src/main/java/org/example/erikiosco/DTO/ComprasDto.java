package org.example.erikiosco.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ComprasDto {
    private Long id;
    private LocalDateTime fecha;
    private Double total;
    private Long proveedorId;
    private Long usuarioId;
    private Boolean activo;
}
