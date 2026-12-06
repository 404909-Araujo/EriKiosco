package org.example.erikiosco.DTO;

import org.example.erikiosco.entity.MotivoAjusteStock;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Una salida de stock sin venta, con el valor informativo al costo. */
public record AjusteStockDto(
        Long id,
        LocalDateTime fecha,
        Long productoId,
        String productoNombre,
        BigDecimal cantidad,
        MotivoAjusteStock motivo,
        String detalle,
        BigDecimal costoUnitario,
        BigDecimal valorTotal,
        String usuarioNombre,
        boolean activo
) {
}
