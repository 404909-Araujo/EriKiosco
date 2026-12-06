package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProductoVendidoDto;
import org.example.erikiosco.DTO.ReporteGastosDto;
import org.example.erikiosco.DTO.ReporteVentasDto;
import org.example.erikiosco.DTO.ResumenCostoDto;
import org.example.erikiosco.DTO.TotalPorMetodoDto;
import org.example.erikiosco.DTO.TotalPorProveedorDto;
import org.example.erikiosco.entity.AjusteStockEntity;
import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.FormaPagoCompra;
import org.example.erikiosco.entity.TipoMovimiento;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.AjustesStockRepository;
import org.example.erikiosco.repository.ComprasRepository;
import org.example.erikiosco.repository.MovimientosCajaRepository;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportesServiceImpl implements ReportesService {

    private static final int MAX_DIAS = 366;

    private final VentasRepository ventasRepository;
    private final ComprasRepository comprasRepository;
    private final MovimientosCajaRepository movimientosCajaRepository;
    private final AjustesStockRepository ajustesStockRepository;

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
    public ReporteGastosDto gastos(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        List<ComprasEntity> compras = comprasRepository.findActivasEntre(inicio, fin);
        BigDecimal totalCompras = compras.stream()
                .map(ComprasEntity::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal comprasConCaja = compras.stream()
                .filter(c -> c.getFormaPago() == FormaPagoCompra.EFECTIVO_CAJA)
                .map(ComprasEntity::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal comprasSinCaja = totalCompras.subtract(comprasConCaja);

        BigDecimal totalEgresosCaja = valor(movimientosCajaRepository
                .totalActivoEntre(TipoMovimiento.EGRESO, inicio, fin)).setScale(2, RoundingMode.HALF_UP);
        // lo que salió de la caja y no fue el pago de una compra (retiros, pagos varios)
        BigDecimal otrosEgresosCaja = totalEgresosCaja.subtract(comprasConCaja).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        // mercadería que salió del stock sin venta: informativa, no es plata que salió de la caja
        List<AjusteStockEntity> ajustes = ajustesStockRepository.findActivosEntre(inicio, fin);
        BigDecimal valorAjustes = ajustes.stream()
                .map(a -> a.getValorTotal() == null ? BigDecimal.ZERO : a.getValorTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new ReporteGastosDto(desde, hasta, compras.size(), totalCompras, comprasConCaja, comprasSinCaja,
                porProveedor(compras), totalEgresosCaja, otrosEgresosCaja,
                totalCompras.add(otrosEgresosCaja).setScale(2, RoundingMode.HALF_UP),
                ajustes.size(), valorAjustes);
    }

    /** Agrupa las compras por proveedor y las ordena de mayor a menor gasto. */
    private static List<TotalPorProveedorDto> porProveedor(List<ComprasEntity> compras) {
        Map<Long, Acumulado> acumulado = new LinkedHashMap<>();
        for (ComprasEntity compra : compras) {
            Long id = compra.getProveedor().getId();
            Acumulado actual = acumulado.get(id);
            acumulado.put(id, actual == null
                    ? new Acumulado(compra.getProveedor().getNombre(), 1, compra.getTotal())
                    : new Acumulado(actual.nombre(), actual.cantidad() + 1, actual.total().add(compra.getTotal())));
        }
        return acumulado.entrySet().stream()
                .map(e -> new TotalPorProveedorDto(e.getKey(), e.getValue().nombre(),
                        e.getValue().cantidad(), e.getValue().total().setScale(2, RoundingMode.HALF_UP)))
                .sorted(Comparator.comparing(TotalPorProveedorDto::total).reversed())
                .toList();
    }

    private record Acumulado(String nombre, long cantidad, BigDecimal total) {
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
