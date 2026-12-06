package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.AjusteStockDto;
import org.example.erikiosco.DTO.AjusteStockRequestDto;
import org.example.erikiosco.entity.AjusteStockEntity;
import org.example.erikiosco.entity.MotivoAjusteStock;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.mappers.AjustesStockMapper;
import org.example.erikiosco.repository.AjustesStockRepository;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.AuditoriaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AjustesStockServiceImplTest {

    private ProductosRepository productosRepository;
    private AjustesStockRepository ajustesRepository;
    private AjustesStockServiceImpl service;

    @BeforeEach
    void setUp() {
        productosRepository = mock(ProductosRepository.class);
        ajustesRepository = mock(AjustesStockRepository.class);
        UsuariosRepository usuariosRepository = mock(UsuariosRepository.class);
        when(usuariosRepository.findById(1L)).thenReturn(Optional.of(usuario()));
        when(ajustesRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new AjustesStockServiceImpl(ajustesRepository, productosRepository, usuariosRepository,
                new AjustesStockMapper(), mock(AuditoriaService.class));
    }

    @Test
    void crearDescuentaStockYValorizaAlCosto() {
        ProductoEntity producto = producto("10.00", "500.00");
        when(productosRepository.findByIdParaActualizarStock(1L)).thenReturn(Optional.of(producto));

        AjusteStockDto dto = service.crear(pedido("2", MotivoAjusteStock.CONSUMO_PROPIO), 1L);

        assertEquals(0, new BigDecimal("8.00").compareTo(producto.getStockActual()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(dto.valorTotal()));
        assertEquals(0, new BigDecimal("500.00").compareTo(dto.costoUnitario()));
        assertEquals("Alfajor", dto.productoNombre());
    }

    @Test
    void crearSinCostoGuardaLosValoresEnNull() {
        ProductoEntity producto = producto("10.00", null);
        when(productosRepository.findByIdParaActualizarStock(1L)).thenReturn(Optional.of(producto));

        AjusteStockDto dto = service.crear(pedido("1", MotivoAjusteStock.ROTURA), 1L);

        assertEquals(null, dto.costoUnitario());
        assertEquals(null, dto.valorTotal());
    }

    @Test
    void noSePuedeDescontarMasQueElStock() {
        ProductoEntity producto = producto("3.00", "500.00");
        when(productosRepository.findByIdParaActualizarStock(1L)).thenReturn(Optional.of(producto));

        assertThrows(BusinessException.class, () -> service.crear(pedido("4", MotivoAjusteStock.VENCIMIENTO), 1L));
        assertEquals(0, new BigDecimal("3.00").compareTo(producto.getStockActual()));
        verify(ajustesRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void anularDevuelveLaMercaderiaAlStock() {
        ProductoEntity producto = producto("8.00", "500.00");
        AjusteStockEntity ajuste = new AjusteStockEntity();
        ajuste.setId(5L);
        ajuste.setProducto(producto);
        ajuste.setUsuario(usuario());
        ajuste.setCantidad(new BigDecimal("2.00"));
        ajuste.setMotivo(MotivoAjusteStock.CONSUMO_PROPIO);
        ajuste.setActivo(true);
        when(ajustesRepository.findById(5L)).thenReturn(Optional.of(ajuste));
        when(productosRepository.findByIdParaActualizarStock(1L)).thenReturn(Optional.of(producto));

        AjusteStockDto dto = service.anular(5L);

        assertEquals(0, new BigDecimal("10.00").compareTo(producto.getStockActual()));
        assertFalse(dto.activo());
    }

    @Test
    void noSePuedeAnularDosVeces() {
        AjusteStockEntity ajuste = new AjusteStockEntity();
        ajuste.setId(5L);
        ajuste.setProducto(producto("1.00", "500.00"));
        ajuste.setUsuario(usuario());
        ajuste.setCantidad(BigDecimal.ONE);
        ajuste.setActivo(false);
        when(ajustesRepository.findById(5L)).thenReturn(Optional.of(ajuste));

        assertThrows(BusinessException.class, () -> service.anular(5L));
    }

    private static AjusteStockRequestDto pedido(String cantidad, MotivoAjusteStock motivo) {
        AjusteStockRequestDto dto = new AjusteStockRequestDto();
        dto.setProductoId(1L);
        dto.setCantidad(new BigDecimal(cantidad));
        dto.setMotivo(motivo);
        return dto;
    }

    private static ProductoEntity producto(String stock, String costo) {
        ProductoEntity producto = new ProductoEntity();
        producto.setId(1L);
        producto.setNombre("Alfajor");
        producto.setPrecio(new BigDecimal("850.00"));
        producto.setStockActual(new BigDecimal(stock));
        producto.setStockMinimo(BigDecimal.ZERO);
        producto.setCosto(costo == null ? null : new BigDecimal(costo));
        producto.setActivo(true);
        return producto;
    }

    private static UsuariosEntity usuario() {
        UsuariosEntity usuario = new UsuariosEntity();
        usuario.setId(1L);
        usuario.setNombre("Dueño");
        usuario.setActivo(true);
        return usuario;
    }
}
