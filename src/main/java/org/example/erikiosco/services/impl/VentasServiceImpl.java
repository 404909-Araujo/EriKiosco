package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.VentaRequestDto;
import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.DetalleVentasEntity;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.entity.VentasEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.VentasMapper;
import org.example.erikiosco.repository.CajaRepository;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.example.erikiosco.services.VentasService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VentasServiceImpl implements VentasService {

    private final VentasRepository ventasRepository;
    private final UsuariosRepository usuariosRepository;
    private final ProductosRepository productosRepository;
    private final CajaRepository cajaRepository;
    private final VentasMapper ventasMapper;

    @Override
    @Transactional(readOnly = true)
    public List<VentasDto> findAll() {
        return ventasRepository.findByActivoTrueOrderByFechaDesc().stream().map(ventasMapper::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VentasDto findById(Long id) {
        return ventasMapper.toDTO(buscarVenta(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VentasDto> findByFecha(LocalDate fecha) {
        return ventasRepository.findActivasEntre(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay())
                .stream().map(ventasMapper::toDTO).toList();
    }

    @Override
    @Transactional
    public VentasDto create(VentaRequestDto request, Long usuarioId) {
        UsuariosEntity usuario = usuariosRepository.findById(usuarioId)
                .orElseThrow(() -> new NotFoundException("No existe el usuario " + usuarioId));
        if (!usuario.getActivo()) {
            throw new BusinessException("El usuario " + usuario.getNombre() + " está inactivo");
        }
        CajaEntity caja = cajaRepository.findByFechaCierreIsNull()
                .orElseThrow(() -> new BusinessException("No hay una caja abierta. Abrila con POST /caja/abrir"));

        VentasEntity venta = new VentasEntity();
        venta.setFecha(LocalDateTime.now());
        venta.setMetodoPago(request.getMetodoPago());
        venta.setUsuario(usuario);
        venta.setCaja(caja);
        venta.setActivo(true);

        BigDecimal total = BigDecimal.ZERO;
        for (VentaRequestDto.ItemVenta item : request.getItems()) {
            ProductoEntity producto = productosRepository.findByIdParaActualizarStock(item.getProductoId())
                    .orElseThrow(() -> new NotFoundException("No existe el producto " + item.getProductoId()));
            if (!Boolean.TRUE.equals(producto.getActivo())) { // en la BD la columna admite NULL
                throw new BusinessException("El producto " + producto.getNombre() + " está inactivo");
            }
            if (producto.getStockActual().compareTo(item.getCantidad()) < 0) {
                throw new BusinessException("Stock insuficiente de " + producto.getNombre()
                        + " (disponible: " + producto.getStockActual().stripTrailingZeros().toPlainString() + ")");
            }
            producto.setStockActual(producto.getStockActual().subtract(item.getCantidad()));

            // el precio sale de la BD, no del cliente, y queda congelado en el detalle
            BigDecimal subtotal = producto.getPrecio().multiply(item.getCantidad()).setScale(2, RoundingMode.HALF_UP);
            DetalleVentasEntity detalle = new DetalleVentasEntity();
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad().setScale(2, RoundingMode.HALF_UP));
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setTotal(subtotal);
            venta.agregarDetalle(detalle);

            total = total.add(subtotal);
        }
        venta.setTotal(total);

        return ventasMapper.toDTO(ventasRepository.save(venta));
    }

    @Override
    @Transactional
    public VentasDto anular(Long id) {
        VentasEntity venta = buscarVenta(id);
        if (!venta.getActivo()) {
            throw new BusinessException("La venta " + id + " ya está anulada");
        }

        for (DetalleVentasEntity detalle : venta.getDetalles()) {
            ProductoEntity producto = productosRepository.findByIdParaActualizarStock(detalle.getProducto().getId())
                    .orElseThrow(() -> new NotFoundException("No existe el producto " + detalle.getProducto().getId()));
            producto.setStockActual(producto.getStockActual().add(detalle.getCantidad()));
        }
        venta.setActivo(false);

        return ventasMapper.toDTO(venta);
    }

    private VentasEntity buscarVenta(Long id) {
        return ventasRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la venta " + id));
    }
}
