package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.DTO.VentaRequestDto;
import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.MetodoPago;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.entity.VentasEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.mappers.VentasMapper;
import org.example.erikiosco.repository.CajaRepository;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.PromocionesRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VentasServiceImplTest {

    private VentasRepository ventasRepository;
    private UsuariosRepository usuariosRepository;
    private ProductosRepository productosRepository;
    private CajaRepository cajaRepository;
    private VentasServiceImpl service;

    private UsuariosEntity cajero;
    private ProductoEntity alfajor;

    @BeforeEach
    void setUp() {
        ventasRepository = mock(VentasRepository.class);
        usuariosRepository = mock(UsuariosRepository.class);
        productosRepository = mock(ProductosRepository.class);
        cajaRepository = mock(CajaRepository.class);
        when(cajaRepository.findByFechaCierreIsNull()).thenReturn(Optional.of(new CajaEntity()));
        service = new VentasServiceImpl(ventasRepository, usuariosRepository, productosRepository, mock(PromocionesRepository.class), cajaRepository, new VentasMapper(), mock(AuditoriaService.class));

        cajero = new UsuariosEntity();
        cajero.setId(1L);
        cajero.setNombre("eri");
        cajero.setActivo(true);

        alfajor = new ProductoEntity();
        alfajor.setId(10L);
        alfajor.setNombre("Alfajor");
        alfajor.setPrecio(new BigDecimal("850.00"));
        alfajor.setStockActual(new BigDecimal("5"));
        alfajor.setActivo(true);

        when(usuariosRepository.findById(1L)).thenReturn(Optional.of(cajero));
        when(productosRepository.findByIdParaActualizarStock(10L)).thenReturn(Optional.of(alfajor));
        when(ventasRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void registrarVenta_descuentaStockYCalculaTotalConPrecioDeLaBD() {
        VentasDto venta = service.create(pedido(new BigDecimal("3")), 1L);

        assertValor("2", alfajor.getStockActual());
        assertValor("2550.00", venta.getTotal());
        assertEquals(1, venta.getItems().size());
        assertValor("850.00", venta.getItems().get(0).getPrecioUnitario());
        assertTrue(venta.getActivo());
    }

    @Test
    void registrarVenta_sinStockSuficiente_falla() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(pedido(new BigDecimal("6")), 1L));

        assertTrue(ex.getMessage().contains("Stock insuficiente"));
        assertValor("5", alfajor.getStockActual());
        verify(ventasRepository, never()).save(any());
    }

    @Test
    void registrarVenta_conProductoInactivo_falla() {
        alfajor.setActivo(false);

        assertThrows(BusinessException.class, () -> service.create(pedido(BigDecimal.ONE), 1L));
    }

    @Test
    void registrarVenta_sinCajaAbierta_falla() {
        when(cajaRepository.findByFechaCierreIsNull()).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(pedido(BigDecimal.ONE), 1L));

        assertTrue(ex.getMessage().contains("caja abierta"));
        assertValor("5", alfajor.getStockActual());
    }

    @Test
    void anularVenta_devuelveElStock() {
        service.create(pedido(new BigDecimal("3")), 1L);
        VentasEntity guardada = capturarVentaGuardada();
        when(ventasRepository.findById(99L)).thenReturn(Optional.of(guardada));

        VentasDto anulada = service.anular(99L);

        assertFalse(anulada.getActivo());
        assertValor("5", alfajor.getStockActual());
    }

    @Test
    void venderPorCajaDescuentaTodasLasUnidadesYUsaElPrecioDeCaja() {
        alfajor.setStockActual(new BigDecimal("24"));
        alfajor.setUnidadesPorCaja(12);
        alfajor.setPrecioCaja(new BigDecimal("9000.00"));

        VentaRequestDto request = pedido(new BigDecimal("2"));
        request.getItems().get(0).setPorCaja(true);
        VentasDto venta = service.create(request, 1L);

        assertValor("0", alfajor.getStockActual()); // 24 - 2 cajas de 12
        assertValor("18000.00", venta.getTotal());
        assertValor("2", venta.getItems().get(0).getCantidad());
        assertEquals(12, venta.getItems().get(0).getUnidadesPorCaja());
        assertValor("9000.00", venta.getItems().get(0).getPrecioUnitario());
    }

    @Test
    void venderPorCajaSinConfigurar_falla() {
        VentaRequestDto request = pedido(BigDecimal.ONE);
        request.getItems().get(0).setPorCaja(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(request, 1L));

        assertTrue(ex.getMessage().contains("no está configurado"));
        assertValor("5", alfajor.getStockActual());
    }

    @Test
    void venderMediaCaja_falla() {
        alfajor.setStockActual(new BigDecimal("24"));
        alfajor.setUnidadesPorCaja(12);
        alfajor.setPrecioCaja(new BigDecimal("9000.00"));

        VentaRequestDto request = pedido(new BigDecimal("0.5"));
        request.getItems().get(0).setPorCaja(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(request, 1L));

        assertTrue(ex.getMessage().contains("enteras"));
        assertValor("24", alfajor.getStockActual());
    }

    @Test
    void anularVentaPorCajaDevuelveTodasLasUnidades() {
        alfajor.setStockActual(new BigDecimal("24"));
        alfajor.setUnidadesPorCaja(12);
        alfajor.setPrecioCaja(new BigDecimal("9000.00"));
        VentaRequestDto request = pedido(BigDecimal.ONE);
        request.getItems().get(0).setPorCaja(true);

        service.create(request, 1L);
        VentasEntity guardada = capturarVentaGuardada();
        when(ventasRepository.findById(99L)).thenReturn(Optional.of(guardada));

        service.anular(99L);

        assertValor("24", alfajor.getStockActual());
    }

    @Test
    void anularVentaYaAnulada_falla() {
        service.create(pedido(BigDecimal.ONE), 1L);
        VentasEntity guardada = capturarVentaGuardada();
        guardada.setActivo(false);
        when(ventasRepository.findById(99L)).thenReturn(Optional.of(guardada));

        assertThrows(BusinessException.class, () -> service.anular(99L));
    }

    // compara BigDecimal por valor (5 == 5.00)
    private static void assertValor(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), () -> "esperado " + esperado + " pero fue " + real);
    }

    private VentaRequestDto pedido(BigDecimal cantidad) {
        VentaRequestDto.ItemVenta item = new VentaRequestDto.ItemVenta();
        item.setProductoId(10L);
        item.setCantidad(cantidad);

        VentaRequestDto request = new VentaRequestDto();
        request.setMetodoPago(MetodoPago.EFECTIVO);
        request.setItems(List.of(item));
        return request;
    }

    private VentasEntity capturarVentaGuardada() {
        var captor = org.mockito.ArgumentCaptor.forClass(VentasEntity.class);
        verify(ventasRepository).save(captor.capture());
        return captor.getValue();
    }
}
