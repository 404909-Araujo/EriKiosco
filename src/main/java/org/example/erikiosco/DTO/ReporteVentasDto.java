package org.example.erikiosco.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Resumen de ventas activas entre dos fechas (ambas inclusive).
 * La ganancia se calcula solo sobre lo vendido con costo conocido; {@code ventasSinCosto} es el resto.
 */
public record ReporteVentasDto(
        LocalDate desde,
        LocalDate hasta,
        Long cantidadVentas,
        BigDecimal total,
        BigDecimal ticketPromedio,
        BigDecimal costo,
        BigDecimal ganancia,
        /** ganancia / ventas con costo conocido (0,25 = 25 %); null si no hay ninguna */
        BigDecimal margen,
        BigDecimal ventasSinCosto,
        List<TotalPorMetodoDto> porMetodoPago,
        List<TotalPorDiaDto> porDia
) {
}
