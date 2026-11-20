package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ActualizacionPreciosDto;
import org.example.erikiosco.DTO.AplicarPreciosDto;
import org.example.erikiosco.DTO.PrecioNuevoDto;
import org.example.erikiosco.DTO.Redondeo;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.services.ActualizacionPreciosService;
import org.example.erikiosco.util.Montos;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActualizacionPreciosServiceImpl implements ActualizacionPreciosService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ProductosRepository productosRepository;
    private final AuditoriaService auditoria;

    @Override
    @Transactional(readOnly = true)
    public List<PrecioNuevoDto> vistaPrevia(ActualizacionPreciosDto pedido) {
        validarQueCambieAlgo(pedido.getPorcentaje(), pedido.getRedondeo());
        String categoria = pedido.getCategoria() == null || pedido.getCategoria().isBlank() ? null : pedido.getCategoria().trim();
        return productosRepository.activosParaActualizarPrecio(categoria, pedido.getIdProveedor()).stream()
                .map(p -> renglon(p, p.getPrecio(), calcular(p.getPrecio(), pedido.getPorcentaje(), pedido.getRedondeo())))
                .toList();
    }

    @Override
    @Transactional
    public List<PrecioNuevoDto> aplicar(AplicarPreciosDto pedido) {
        validarQueCambieAlgo(pedido.getPorcentaje(), pedido.getRedondeo());

        Map<Long, BigDecimal> vistos = new LinkedHashMap<>();
        for (AplicarPreciosDto.ProductoAActualizar item : pedido.getProductos()) {
            if (vistos.put(item.getProductoId(), item.getPrecioActual()) != null) {
                throw new BusinessException("El producto " + item.getProductoId() + " está repetido");
            }
        }

        Map<Long, ProductoEntity> productos = productosRepository.findAllById(vistos.keySet()).stream()
                .collect(Collectors.toMap(ProductoEntity::getId, Function.identity()));

        List<PrecioNuevoDto> resultado = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> visto : vistos.entrySet()) {
            ProductoEntity p = productos.get(visto.getKey());
            if (p == null) {
                throw new NotFoundException("No existe el producto " + visto.getKey());
            }
            // si el precio no es el de la vista previa, alguien lo cambió (o este pedido ya se aplicó):
            // la excepción hace rollback y no queda ningún precio a medias
            if (p.getPrecio().compareTo(visto.getValue()) != 0) {
                throw new BusinessException("El precio de " + p.getNombre() + " cambió desde la vista previa (ahora es "
                        + Montos.formatear(p.getPrecio()) + "). Generá la vista previa de nuevo; no se modificó ningún precio.");
            }
            BigDecimal anterior = p.getPrecio();
            p.setPrecio(calcular(anterior, pedido.getPorcentaje(), pedido.getRedondeo()));
            resultado.add(renglon(p, anterior, p.getPrecio()));
        }
        auditoria.registrar("ACTUALIZAR_PRECIOS", "Producto", null,
                pedido.getPorcentaje().stripTrailingZeros().toPlainString() + " % (redondeo " + pedido.getRedondeo() + ") a "
                        + resultado.size() + " productos: " + resultado.stream()
                        .map(r -> r.nombre() + " " + Montos.formatear(r.precioActual()) + " -> " + Montos.formatear(r.precioNuevo()))
                        .collect(Collectors.joining("; ")));
        return resultado;
    }

    /** precio × (1 + porcentaje / 100), redondeado como se pidió. Nunca da negativo. */
    static BigDecimal calcular(BigDecimal precio, BigDecimal porcentaje, Redondeo redondeo) {
        BigDecimal factor = BigDecimal.ONE.add(porcentaje.divide(CIEN, 6, RoundingMode.HALF_UP));
        BigDecimal nuevo = precio.multiply(factor).setScale(2, RoundingMode.HALF_UP);
        return redondeo.aplicar(nuevo.max(BigDecimal.ZERO));
    }

    private static void validarQueCambieAlgo(BigDecimal porcentaje, Redondeo redondeo) {
        if (porcentaje.signum() == 0 && redondeo == Redondeo.NINGUNO) {
            throw new BusinessException("Con 0 % y sin redondeo no cambia ningún precio");
        }
    }

    private static PrecioNuevoDto renglon(ProductoEntity p, BigDecimal anterior, BigDecimal nuevo) {
        return new PrecioNuevoDto(p.getId(), p.getNombre(), p.getCategoria(), p.getProveedor().getNombre(), anterior, nuevo);
    }
}
