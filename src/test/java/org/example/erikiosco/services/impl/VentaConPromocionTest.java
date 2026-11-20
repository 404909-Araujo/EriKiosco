package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.DTO.DetalleDto;
import org.example.erikiosco.DTO.VentaRequestDto;
import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.MetodoPago;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.PromocionEntity;
import org.example.erikiosco.entity.PromocionProductoEntity;
import org.example.erikiosco.entity.UsuariosEntity;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Venta de promociones: "Merienda" = 2 alfajores ($850 c/u) + 1 gaseosa ($1500) por $2500 (regular: $3200). */
class VentaConPromocionTest {

    private VentasServiceImpl service;
    private ProductoEntity alfajor;
    private ProductoEntity gaseosa;
    private PromocionEntity merienda;

    @BeforeEach
    void setUp() {
        VentasRepository ventasRepository = mock(VentasRepository.class);
        UsuariosRepository usuariosRepository = mock(UsuariosRepository.class);
        ProductosRepository productosRepository = mock(ProductosRepository.class);
        PromocionesRepository promocionesRepository = mock(PromocionesRepository.class);
        CajaRepository cajaRepository = mock(CajaRepository.class);
        service = new VentasServiceImpl(ventasRepository, usuariosRepository, productosRepository,
                promocionesRepository, cajaRepository, new VentasMapper(), mock(AuditoriaService.class));

        UsuariosEntity cajero = new UsuariosEntity();
        cajero.setId(1L);
        cajero.setNombre("eri");
        cajero.setActivo(true);

        alfajor = producto(10L, "Alfajor", "850.00", "5");
        gaseosa = producto(11L, "Gaseosa", "1500.00", "10");

        merienda = new PromocionEntity();
        merienda.setId(7L);
        merienda.setNombre("Merienda");
        merienda.setPrecio(new BigDecimal("2500.00"));
        merienda.setActivo(true);
        merienda.agregarProducto(componente(alfajor, "2"));
        merienda.agregarProducto(componente(gaseosa, "1"));

        when(usuariosRepository.findById(1L)).thenReturn(Optional.of(cajero));
        when(cajaRepository.findByFechaCierreIsNull()).thenReturn(Optional.of(new CajaEntity()));
        when(productosRepository.findByIdParaActualizarStock(10L)).thenReturn(Optional.of(alfajor));
        when(productosRepository.findByIdParaActualizarStock(11L)).thenReturn(Optional.of(gaseosa));
        when(promocionesRepository.findById(7L)).thenReturn(Optional.of(merienda));
        when(ventasRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void venderPromocion_descuentaElStockDeCadaProducto_yLosRenglonesSumanElPrecioPromocional() {
        VentasDto venta = service.create(pedido(2, null), 1L);

        assertValor("5000.00", venta.getTotal());          // 2 promos x $2500
        assertValor("1", alfajor.getStockActual());        // 5 - (2 x 2)
        assertValor("8", gaseosa.getStockActual());        // 10 - (1 x 2)

        assertEquals(2, venta.getItems().size());
        BigDecimal suma = venta.getItems().stream().map(DetalleDto::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertValor("5000.00", suma);
        assertTrue(venta.getItems().stream().allMatch(d -> "Merienda".equals(d.getPromocionNombre())));
        // reparto proporcional al precio regular: gaseosa 1500/3200, alfajores 1700/3200
        assertValor("2343.75", renglon(venta, "Gaseosa").getSubtotal());
        assertValor("2656.25", renglon(venta, "Alfajor").getSubtotal());
    }

    @Test
    void promocionYProductoSueltoEnLaMismaVenta() {
        VentasDto venta = service.create(pedido(1, new BigDecimal("1")), 1L);

        assertValor("3350.00", venta.getTotal());          // 1 alfajor suelto $850 + promo $2500
        assertValor("2", alfajor.getStockActual());        // 5 - 1 suelto - 2 de la promo
        assertEquals(3, venta.getItems().size());
        assertEquals(1, venta.getItems().stream().filter(d -> d.getPromocionId() == null).count());
    }

    @Test
    void promocionSinStockSuficiente_falla() {
        // 3 promos necesitan 6 alfajores y hay 5
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(pedido(3, null), 1L));
        assertTrue(ex.getMessage().contains("Stock insuficiente de Alfajor"));
    }

    @Test
    void promocionDesactivada_noSeVende() {
        merienda.setActivo(false);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(pedido(1, null), 1L));
        assertTrue(ex.getMessage().contains("no está vigente"));
    }

    @Test
    void promocionVencida_noSeVende() {
        merienda.setFechaHasta(LocalDate.now().minusDays(1));
        assertThrows(BusinessException.class, () -> service.create(pedido(1, null), 1L));
        assertValor("5", alfajor.getStockActual());
    }

    @Test
    void promocionDeUnSoloProducto_elPrecioUnitarioQuedaRebajado() {
        // "2 alfajores por $1500" (regular $1700)
        merienda.getProductos().removeIf(c -> c.getProducto() == gaseosa);
        merienda.setPrecio(new BigDecimal("1500.00"));

        VentasDto venta = service.create(pedido(1, null), 1L);

        assertValor("1500.00", venta.getTotal());
        assertValor("750.00", venta.getItems().get(0).getPrecioUnitario());
        assertValor("3", alfajor.getStockActual());
    }

    // ---------- helpers ----------

    private VentaRequestDto pedido(int promos, BigDecimal alfajoresSueltos) {
        VentaRequestDto request = new VentaRequestDto();
        request.setMetodoPago(MetodoPago.EFECTIVO);

        VentaRequestDto.PromocionVendida promo = new VentaRequestDto.PromocionVendida();
        promo.setPromocionId(7L);
        promo.setCantidad(promos);
        request.setPromociones(List.of(promo));

        if (alfajoresSueltos != null) {
            VentaRequestDto.ItemVenta item = new VentaRequestDto.ItemVenta();
            item.setProductoId(10L);
            item.setCantidad(alfajoresSueltos);
            request.setItems(List.of(item));
        }
        return request;
    }

    private static ProductoEntity producto(long id, String nombre, String precio, String stock) {
        ProductoEntity p = new ProductoEntity();
        p.setId(id);
        p.setNombre(nombre);
        p.setPrecio(new BigDecimal(precio));
        p.setStockActual(new BigDecimal(stock));
        p.setActivo(true);
        return p;
    }

    private static PromocionProductoEntity componente(ProductoEntity producto, String cantidad) {
        PromocionProductoEntity c = new PromocionProductoEntity();
        c.setProducto(producto);
        c.setCantidad(new BigDecimal(cantidad));
        return c;
    }

    private static DetalleDto renglon(VentasDto venta, String producto) {
        return venta.getItems().stream().filter(d -> d.getProductoNombre().equals(producto)).findFirst().orElseThrow();
    }

    // compara BigDecimal por valor (5 == 5.00)
    private static void assertValor(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), () -> "esperado " + esperado + " pero fue " + real);
    }
}
