package org.example.erikiosco.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Resumen de ventas activas entre dos fechas (ambas inclusive). */
public record ReporteVentasDto(
        LocalDate desde,
        LocalDate hasta,
        Long cantidadVentas,
        BigDecimal total,
        BigDecimal ticketPromedio,
        List<TotalPorMetodoDto> porMetodoPago,
        List<TotalPorDiaDto> porDia
) {
}
