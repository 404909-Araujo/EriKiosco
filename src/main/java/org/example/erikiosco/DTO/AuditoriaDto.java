package org.example.erikiosco.DTO;

import java.time.LocalDateTime;

public record AuditoriaDto(Long id, LocalDateTime fecha, String usuarioNombre, String accion, String entidad,
                           Long idEntidad, String detalle) {
}
