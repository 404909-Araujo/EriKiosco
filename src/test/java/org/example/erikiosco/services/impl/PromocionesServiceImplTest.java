package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.PromocionDto;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.PromocionEntity;
import org.example.erikiosco.entity.PromocionProductoEntity;
import org.example.erikiosco.mappers.PromocionesMapper;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.PromocionesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** La promo marcada "hasta agotar stock" deja de ofrecerse cuando no alcanza el stock. */
class PromocionesServiceImplTest {

    private PromocionesRepository promocionesRepository;
    private PromocionesServiceImpl service;

    @BeforeEach
    void setUp() {
        promocionesRepository = mock(PromocionesRepository.class);
        service = new PromocionesServiceImpl(promocionesRepository, mock(ProductosRepository.class), new PromocionesMapper());
    }

    @Test
    void promoQueTerminaAlAgotarStock_noSeOfreceSinStock() {
        when(promocionesRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(promo(true, "0")));

        assertTrue(service.listar(true).isEmpty());
        // el administrador la sigue viendo para poder editar o desactivar
        assertEquals(1, service.listar(false).size());
    }

    @Test
    void promoQueTerminaAlAgotarStock_seOfreceConStock() {
        when(promocionesRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(promo(true, "5")));

        List<PromocionDto> vigentes = service.listar(true);
        assertEquals(1, vigentes.size());
        assertEquals(2, vigentes.get(0).getDisponibles()); // 5 unidades / 2 por promo
    }

    @Test
    void promoSinLaMarca_seOfreceAunqueNoHayaStock() {
        when(promocionesRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(promo(false, "0")));

        assertEquals(1, service.listar(true).size());
    }

    private static PromocionEntity promo(boolean cortaAlAgotarStock, String stock) {
        ProductoEntity producto = new ProductoEntity();
        producto.setId(1L);
        producto.setNombre("Alfajor");
        producto.setPrecio(new BigDecimal("850.00"));
        producto.setStockActual(new BigDecimal(stock));
        producto.setStockMinimo(BigDecimal.ZERO);
        producto.setActivo(true);

        PromocionEntity promo = new PromocionEntity();
        promo.setId(7L);
        promo.setNombre("Merienda");
        promo.setPrecio(new BigDecimal("1500.00"));
        promo.setActivo(true);
        promo.setCortaAlAgotarStock(cortaAlAgotarStock);

        PromocionProductoEntity item = new PromocionProductoEntity();
        item.setProducto(producto);
        item.setCantidad(new BigDecimal("2"));
        promo.agregarProducto(item);
        return promo;
    }
}
