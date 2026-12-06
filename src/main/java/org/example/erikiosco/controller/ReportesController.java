package org.example.erikiosco.controller;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProductoVendidoDto;
import org.example.erikiosco.DTO.ReporteGastosDto;
import org.example.erikiosco.DTO.ReporteVentasDto;
import org.example.erikiosco.services.ReportesService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Reportes (solo ADMIN). Sin fechas, toman el mes en curso. */
@RestController
@RequestMapping("/reportes")
@RequiredArgsConstructor
public class ReportesController {

    private final ReportesService reportesService;

    /** Ej: /reportes/ventas?desde=2026-09-01&hasta=2026-09-30 */
    @GetMapping("/ventas")
    public ReporteVentasDto ventas(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now();
        LocalDate inicio = desde != null ? desde : fin.withDayOfMonth(1);
        return reportesService.ventas(inicio, fin);
    }

    /** Ej: /reportes/gastos?desde=2026-09-01&hasta=2026-09-30 */
    @GetMapping("/gastos")
    public ReporteGastosDto gastos(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now();
        LocalDate inicio = desde != null ? desde : fin.withDayOfMonth(1);
        return reportesService.gastos(inicio, fin);
    }

    /** Ej: /reportes/productos-mas-vendidos?desde=2026-09-01&hasta=2026-09-30&limite=10 */
    @GetMapping("/productos-mas-vendidos")
    public List<ProductoVendidoDto> masVendidos(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                                @RequestParam(defaultValue = "10") int limite) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now();
        LocalDate inicio = desde != null ? desde : fin.withDayOfMonth(1);
        return reportesService.masVendidos(inicio, fin, limite);
    }
}
