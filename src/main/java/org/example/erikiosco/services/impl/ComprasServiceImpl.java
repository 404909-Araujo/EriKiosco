package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.CompraRequestDto;
import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.DetalleComprasEntity;
import org.example.erikiosco.entity.FormaPagoCompra;
import org.example.erikiosco.entity.MovimientoCajaEntity;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.ComprasMapper;
import org.example.erikiosco.repository.ComprasRepository;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.CajaService;
import org.example.erikiosco.services.ComprasService;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ComprasServiceImpl implements ComprasService {

    private final ComprasRepository comprasRepository;
    private final ProveedoresRepository proveedoresRepository;
    private final UsuariosRepository usuariosRepository;
    private final ProductosRepository productosRepository;
    private final ComprasMapper comprasMappers;
    private final CajaService cajaService;
    private final AuditoriaService auditoria;

    @Override
    @Transactional(readOnly = true)
    public List<ComprasDto> findAll() {
        return comprasRepository.findByActivoTrueOrderByFechaDesc()
                .stream().map(comprasMappers::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ComprasDto findById(Long id) {
        return comprasMappers.toDTO(buscarCompra(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComprasDto> findByFecha(LocalDate fecha) {

        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.plusDays(1).atStartOfDay();

        return comprasRepository.findActivasEntre(desde, hasta)
                .stream().map(comprasMappers::toDTO).toList();
    }

    @Override
    @Transactional
    public ComprasDto create(CompraRequestDto request, Long usuarioId) {

        ProveedoresEntity proveedor = proveedoresRepository.findById(request.getProveedorId())
                .orElseThrow(() -> new NotFoundException("No existe el proveedor " + request.getProveedorId()));
        if (!proveedor.getActivo()) {
            throw new BusinessException("El proveedor " + proveedor.getNombre() + " está inactivo");
        }
        UsuariosEntity user = usuariosRepository.findById(usuarioId)
                .orElseThrow(() -> new NotFoundException("No existe el usuario " + usuarioId));
        if (!user.getActivo()) {
            throw new BusinessException("El usuario " + user.getNombre() + " está inactivo");
        }

        ComprasEntity compra = new ComprasEntity();
        compra.setFecha(LocalDateTime.now());
        compra.setProveedor(proveedor);
        compra.setUsuario(user);
        compra.setActivo(true);
        compra.setFormaPago(request.getFormaPago());

        BigDecimal total = BigDecimal.ZERO;
        for (CompraRequestDto.ItemCompra item : request.getItems()) {
            ProductoEntity producto = productosRepository.findByIdParaActualizarStock(item.getProductoId())
                    .orElseThrow(() -> new NotFoundException("No existe el producto " + item.getProductoId()));
            producto.setStockActual(producto.getStockActual().add(item.getCantidad()));
            // el costo del producto pasa a ser lo último que se pagó por él
            producto.setCosto(item.getPrecioUnitario().setScale(2, RoundingMode.HALF_UP));

            DetalleComprasEntity detalle = new DetalleComprasEntity();
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad().setScale(2, RoundingMode.HALF_UP));
            detalle.setPrecioUnitario(item.getPrecioUnitario().setScale(2, RoundingMode.HALF_UP));
            compra.agregarDetalle(detalle);

            total = total.add(item.getPrecioUnitario().multiply(item.getCantidad()).setScale(2, RoundingMode.HALF_UP));
        }
        compra.setTotal(total);
        comprasRepository.save(compra);

        if (request.getFormaPago() == FormaPagoCompra.EFECTIVO_CAJA && total.signum() > 0) {
            compra.setMovimientoCaja(cajaService.egresoPorCompra(total,
                    "Compra #" + compra.getId() + " a " + proveedor.getNombre(), user));
        }
        return comprasMappers.toDTO(compra);
    }

    @Override
    @Transactional
    public ComprasDto anular(Long id) {
        ComprasEntity compra = buscarCompra(id);
        if (!compra.getActivo()) {
            throw new BusinessException("La compra " + id + " ya está anulada");
        }

        // si parte de lo comprado ya se vendió, el stock quedaría negativo: no se permite
        for (DetalleComprasEntity detalle : compra.getDetalles()) {
            ProductoEntity producto = productosRepository.findByIdParaActualizarStock(detalle.getProducto().getId())
                    .orElseThrow(() -> new NotFoundException("No existe el producto " + detalle.getProducto().getId()));
            BigDecimal nuevoStock = producto.getStockActual().subtract(detalle.getCantidad());
            if (nuevoStock.signum() < 0) {
                throw new BusinessException("No se puede anular la compra: el stock de "
                        + producto.getNombre() + " quedaría negativo");
            }
            producto.setStockActual(nuevoStock);
        }
        compra.setActivo(false);
        auditoria.registrar("ANULAR_COMPRA", "Compra", compra.getId(),
                "Compra de " + org.example.erikiosco.util.Montos.formatear(compra.getTotal()) + " a " + compra.getProveedor().getNombre() + " del " + compra.getFecha().toLocalDate());

        // si se pagó con la caja y esa caja sigue abierta, la plata vuelve a la caja;
        // si ya cerró, el egreso queda porque ese día la plata salió
        MovimientoCajaEntity pago = compra.getMovimientoCaja();
        if (pago != null && pago.getActivo() && pago.getCaja().estaAbierta()) {
            pago.setActivo(false);
        }

        return comprasMappers.toDTO(compra);
    }

    private ComprasEntity buscarCompra(Long id) {
        return comprasRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la compra " + id));
    }
}
