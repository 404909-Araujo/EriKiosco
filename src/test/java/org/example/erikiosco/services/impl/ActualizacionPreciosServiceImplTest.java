package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.DTO.AplicarPreciosDto;
import org.example.erikiosco.DTO.PrecioNuevoDto;
import org.example.erikiosco.DTO.Redondeo;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.ProductosRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActualizacionPreciosServiceImplTest {

    @Mock
    ProductosRepository productosRepository;

    @Mock
    AuditoriaService auditoria;

    @InjectMocks
    ActualizacionPreciosServiceImpl service;

    @ParameterizedTest(name = "{0} {1}% {2} = {3}")
    @CsvSource({
            "850,    10,  NINGUNO,   935.00",
            "850,    10,  DIEZ,      940.00",
            "1437,   0,   CINCUENTA, 1450.00",
            "1500,   0,   CIEN,      1500.00", // ya es múltiplo: no cambia
            "999.99, 15,  PESO,      1150.00", // 1149.99 sube a 1150
            "1000,   -10, NINGUNO,   900.00",
            "1000,   -10, CIEN,      900.00",
            "333.33, 7.5, NINGUNO,   358.33",
            "0,      20,  CIEN,      0.00",
    })
    void calculaElPrecioNuevo(String precio, String porcentaje, Redondeo redondeo, String esperado) {
        BigDecimal nuevo = ActualizacionPreciosServiceImpl.calcular(new BigDecimal(precio), new BigDecimal(porcentaje), redondeo);
        assertThat(nuevo).isEqualByComparingTo(esperado);
        assertThat(nuevo.scale()).isEqualTo(2);
    }

    @Test
    void ceroPorCientoSinRedondeo_noSePermite() {
        AplicarPreciosDto pedido = pedido("0", Redondeo.NINGUNO, item(1L, "100"));
        assertThatThrownBy(() -> service.aplicar(pedido)).isInstanceOf(BusinessException.class);
    }

    @Test
    void siUnPrecioCambioDesdeLaVistaPrevia_noSeTocaNinguno() {
        ProductoEntity alfajor = producto(1L, "Alfajor", "850.00");
        ProductoEntity gaseosa = producto(2L, "Gaseosa", "1600.00"); // en la vista previa estaba a 1500
        when(productosRepository.findAllById(any())).thenReturn(List.of(alfajor, gaseosa));

        AplicarPreciosDto pedido = pedido("10", Redondeo.NINGUNO, item(1L, "850"), item(2L, "1500"));

        assertThatThrownBy(() -> service.aplicar(pedido))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Gaseosa");
        // el alfajor se modificó en memoria, pero la excepción hace rollback de la transacción
    }

    @Test
    void aplicaElPorcentajeYDevuelveAntesYDespues() {
        ProductoEntity alfajor = producto(1L, "Alfajor", "850.00");
        when(productosRepository.findAllById(any())).thenReturn(List.of(alfajor));

        List<PrecioNuevoDto> resultado = service.aplicar(pedido("10", Redondeo.DIEZ, item(1L, "850")));

        assertThat(alfajor.getPrecio()).isEqualByComparingTo("940");
        assertThat(resultado).singleElement().satisfies(r -> {
            assertThat(r.precioActual()).isEqualByComparingTo("850");
            assertThat(r.precioNuevo()).isEqualByComparingTo("940");
        });
    }

    @Test
    void productoRepetido_noSePermite() {
        AplicarPreciosDto pedido = pedido("10", Redondeo.NINGUNO, item(1L, "850"), item(1L, "850"));
        assertThatThrownBy(() -> service.aplicar(pedido)).isInstanceOf(BusinessException.class);
    }

    private static AplicarPreciosDto pedido(String porcentaje, Redondeo redondeo, AplicarPreciosDto.ProductoAActualizar... items) {
        AplicarPreciosDto dto = new AplicarPreciosDto();
        dto.setPorcentaje(new BigDecimal(porcentaje));
        dto.setRedondeo(redondeo);
        dto.setProductos(List.of(items));
        return dto;
    }

    private static AplicarPreciosDto.ProductoAActualizar item(Long id, String precio) {
        AplicarPreciosDto.ProductoAActualizar item = new AplicarPreciosDto.ProductoAActualizar();
        item.setProductoId(id);
        item.setPrecioActual(new BigDecimal(precio));
        return item;
    }

    private static ProductoEntity producto(Long id, String nombre, String precio) {
        ProveedoresEntity proveedor = new ProveedoresEntity();
        proveedor.setNombre("Distribuidora");
        ProductoEntity p = new ProductoEntity();
        p.setId(id);
        p.setNombre(nombre);
        p.setCategoria("Varios");
        p.setPrecio(new BigDecimal(precio));
        p.setProveedor(proveedor);
        return p;
    }
}
