package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AjusteStockDto;
import org.example.erikiosco.DTO.AjusteStockRequestDto;
import org.example.erikiosco.entity.AjusteStockEntity;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.AjustesStockMapper;
import org.example.erikiosco.repository.AjustesStockRepository;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.AjustesStockService;
import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.util.Montos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AjustesStockServiceImpl implements AjustesStockService {

    private final AjustesStockRepository ajustesRepository;
    private final ProductosRepository productosRepository;
    private final UsuariosRepository usuariosRepository;
    private final AjustesStockMapper ajustesMapper;
    private final AuditoriaService auditoria;

    @Override
    @Transactional(readOnly = true)
    public List<AjusteStockDto> listar(LocalDate fecha) {
        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.plusDays(1).atStartOfDay();
        return ajustesRepository.findActivosEntre(desde, hasta).stream()
                .map(ajustesMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public AjusteStockDto crear(AjusteStockRequestDto request, Long usuarioId) {
        ProductoEntity producto = productosRepository.findByIdParaActualizarStock(request.getProductoId())
                .orElseThrow(() -> new NotFoundException("No existe el producto " + request.getProductoId()));
        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new BusinessException("El producto " + producto.getNombre() + " está inactivo");
        }
        UsuariosEntity usuario = usuariosRepository.findById(usuarioId)
                .orElseThrow(() -> new NotFoundException("No existe el usuario " + usuarioId));

        BigDecimal cantidad = request.getCantidad().setScale(2, RoundingMode.HALF_UP);
        if (producto.getStockActual().compareTo(cantidad) < 0) {
            throw new BusinessException("No se puede descontar " + cantidad.toPlainString()
                    + ": en stock hay " + producto.getStockActual().toPlainString() + " de " + producto.getNombre());
        }
        producto.setStockActual(producto.getStockActual().subtract(cantidad));

        AjusteStockEntity ajuste = new AjusteStockEntity();
        ajuste.setFecha(LocalDateTime.now());
        ajuste.setProducto(producto);
        ajuste.setUsuario(usuario);
        ajuste.setCantidad(cantidad);
        ajuste.setMotivo(request.getMotivo());
        ajuste.setDetalle(limpiar(request.getDetalle()));
        ajuste.setCostoUnitario(producto.getCosto());
        ajuste.setValorTotal(producto.getCosto() == null
                ? null
                : producto.getCosto().multiply(cantidad).setScale(2, RoundingMode.HALF_UP));
        ajuste.setActivo(true);
        ajustesRepository.save(ajuste);

        auditoria.registrar("AJUSTE_STOCK", "AjusteStock", ajuste.getId(),
                request.getMotivo().getEtiqueta() + ": " + cantidad.toPlainString() + " × " + producto.getNombre()
                        + (ajuste.getValorTotal() == null ? " (sin costo cargado)" : " (valor " + Montos.formatear(ajuste.getValorTotal()) + ")"));
        return ajustesMapper.toDTO(ajuste);
    }

    @Override
    @Transactional
    public AjusteStockDto anular(Long id) {
        AjusteStockEntity ajuste = ajustesRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el ajuste de stock " + id));
        if (!Boolean.TRUE.equals(ajuste.getActivo())) {
            throw new BusinessException("El ajuste de stock " + id + " ya está anulado");
        }
        ProductoEntity producto = productosRepository.findByIdParaActualizarStock(ajuste.getProducto().getId())
                .orElseThrow(() -> new NotFoundException("No existe el producto " + ajuste.getProducto().getId()));
        producto.setStockActual(producto.getStockActual().add(ajuste.getCantidad()));
        ajuste.setActivo(false);

        auditoria.registrar("ANULAR_AJUSTE_STOCK", "AjusteStock", ajuste.getId(),
                "Se devolvieron " + ajuste.getCantidad().toPlainString() + " × " + producto.getNombre() + " al stock");
        return ajustesMapper.toDTO(ajuste);
    }

    private static String limpiar(String detalle) {
        if (detalle == null) return null;
        String limpio = detalle.trim();
        return limpio.isEmpty() ? null : limpio;
    }
}
