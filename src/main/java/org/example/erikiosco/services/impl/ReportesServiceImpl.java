package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProductoVendidoDto;
import org.example.erikiosco.DTO.ReporteVentasDto;
import org.example.erikiosco.DTO.ResumenCostoDto;
import org.example.erikiosco.DTO.TotalPorMetodoDto;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.VentasRepository;
import org.example.erikiosco.services.ReportesService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportesServiceImpl implements ReportesService {

    private static final int MAX_DIAS = 366;

    private final VentasRepository ventasRepository;

    @Override
    @Transactional(readOnly = true)
    public ReporteVentasDto ventas(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        List<TotalPorMetodoDto> porMetodo = ventasRepository.totalesPorMetodoEntre(inicio, fin);
        long cantidad = porMetodo.stream().mapToLong(TotalPorMetodoDto::cantidad).sum();
        BigDecimal total = porMetodo.stream().map(TotalPorMetodoDto::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal promedio = cantidad == 0 ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP);

        ResumenCostoDto costos = ventasRepository.costosEntre(inicio, fin);
        BigDecimal ventasConCosto = valor(costos.ventasConCosto());
        BigDecimal costo = valor(costos.costo()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal ganancia = ventasConCosto.subtract(costo);
        BigDecimal margen = ventasConCosto.signum() == 0 ? null : ganancia.divide(ventasConCosto, 4, RoundingMode.HALF_UP);
        // lo que no tiene costo: renglones de productos sin costo y ventas viejas sin detalle
        BigDecimal ventasSinCosto = total.subtract(ventasConCosto);

        return new ReporteVentasDto(desde, hasta, cantidad, total, promedio, costo, ganancia, margen, ventasSinCosto, porMetodo,
                ventasRepository.totalesPorDiaEntre(inicio, fin));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoVendidoDto> masVendidos(LocalDate desde, LocalDate hasta, int limite) {
        validarRango(desde, hasta);
        if (limite < 1 || limite > 100) {
            throw new BusinessException("El límite debe estar entre 1 y 100");
        }
        return ventasRepository.masVendidosEntre(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(),
                PageRequest.of(0, limite));
    }

    private static BigDecimal valor(BigDecimal x) {
        return x == null ? BigDecimal.ZERO : x;
    }

    private static void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new BusinessException("'desde' no puede ser posterior a 'hasta'");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) >= MAX_DIAS) {
            throw new BusinessException("El rango no puede superar " + MAX_DIAS + " días");
        }
    }
}
