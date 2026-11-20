package org.example.erikiosco.DTO;

import org.example.erikiosco.entity.TipoMovimiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoCajaDto(
        Long id,
        Long cajaId,
        LocalDateTime fecha,
        TipoMovimiento tipo,
        BigDecimal monto,
        String motivo,
        String usuarioNombre,
        boolean activo) {
}
