package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.ReporteGastosDto;
import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.FormaPagoCompra;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.entity.TipoMovimiento;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.AjustesStockRepository;
import org.example.erikiosco.repository.ComprasRepository;
import org.example.erikiosco.repository.MovimientosCajaRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportesServiceImplTest {

    private ComprasRepository comprasRepository;
    private MovimientosCajaRepository movimientosRepository;
    private AjustesStockRepository ajustesRepository;
    private ReportesServiceImpl service;

    @BeforeEach
    void setUp() {
        comprasRepository = mock(ComprasRepository.class);
        movimientosRepository = mock(MovimientosCajaRepository.class);
        ajustesRepository = mock(AjustesStockRepository.class);
        service = new ReportesServiceImpl(mock(VentasRepository.class), comprasRepository, movimientosRepository, ajustesRepository);
    }

    @Test
    void sumaComprasYOtrosEgresosDeCaja() {
        when(comprasRepository.findActivasEntre(any(), any())).thenReturn(List.of(
                compra("10000.00", FormaPagoCompra.EFECTIVO_CAJA, proveedor(1L, "Distribuidora Norte")),
                compra("5000.00", FormaPagoCompra.TRANSFERENCIA, proveedor(2L, "Bebidas Sur"))));
        when(movimientosRepository.totalActivoEntre(eq(TipoMovimiento.EGRESO), any(), any()))
                .thenReturn(new BigDecimal("12000.00"));

        ReporteGastosDto r = service.gastos(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6));

        assertEquals(2, r.cantidadCompras());
        assertEquals(new BigDecimal("15000.00"), r.totalCompras());
        assertEquals(new BigDecimal("10000.00"), r.comprasConCaja());
        assertEquals(new BigDecimal("5000.00"), r.comprasSinCaja());
        // de los 12000 que salieron de la caja, 10000 fueron la compra: 2000 son otros egresos
        assertEquals(new BigDecimal("12000.00"), r.totalEgresosCaja());
        assertEquals(new BigDecimal("2000.00"), r.otrosEgresosCaja());
        assertEquals(new BigDecimal("17000.00"), r.totalSalidas());
        assertEquals(2, r.porProveedor().size());
        assertEquals("Distribuidora Norte", r.porProveedor().get(0).proveedorNombre());
        assertEquals(0, r.cantidadAjustesStock());
        assertEquals(new BigDecimal("0.00"), r.valorAjustesStock());
    }

    @Test
    void otrosEgresosNuncaQuedaEnNegativo() {
        when(comprasRepository.findActivasEntre(any(), any()))
                .thenReturn(List.of(compra("10000.00", FormaPagoCompra.EFECTIVO_CAJA, proveedor(1L, "Norte"))));
        when(movimientosRepository.totalActivoEntre(eq(TipoMovimiento.EGRESO), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        ReporteGastosDto r = service.gastos(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6));

        assertEquals(new BigDecimal("0.00"), r.otrosEgresosCaja());
        assertEquals(new BigDecimal("10000.00"), r.totalSalidas());
    }

    @Test
    void rangoInvalido_noSeCalcula() {
        assertThrows(BusinessException.class,
                () -> service.gastos(LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 1)));
    }

    private static ComprasEntity compra(String total, FormaPagoCompra forma, ProveedoresEntity proveedor) {
        ComprasEntity compra = new ComprasEntity();
        compra.setFecha(LocalDateTime.now());
        compra.setTotal(new BigDecimal(total));
        compra.setFormaPago(forma);
        compra.setProveedor(proveedor);
        compra.setActivo(true);
        return compra;
    }

    private static ProveedoresEntity proveedor(Long id, String nombre) {
        ProveedoresEntity proveedor = new ProveedoresEntity();
        proveedor.setId(id);
        proveedor.setNombre(nombre);
        return proveedor;
    }
}
