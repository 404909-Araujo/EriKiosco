package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ProductoVendidoDto;
import org.example.erikiosco.DTO.ReporteGastosDto;
import org.example.erikiosco.DTO.ReporteVentasDto;

import java.time.LocalDate;
import java.util.List;

public interface ReportesService {
    /** Ventas entre dos fechas, ambas inclusive. */
    ReporteVentasDto ventas(LocalDate desde, LocalDate hasta);
    /** Compras y otras salidas de plata entre dos fechas, ambas inclusive. */
    ReporteGastosDto gastos(LocalDate desde, LocalDate hasta);
    /** Los productos más vendidos (por cantidad) entre dos fechas, ambas inclusive. */
    List<ProductoVendidoDto> masVendidos(LocalDate desde, LocalDate hasta, int limite);
}
