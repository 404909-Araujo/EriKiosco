package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.VentaRequestDto;
import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.DetalleVentasEntity;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.PromocionEntity;
import org.example.erikiosco.entity.PromocionProductoEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.entity.VentasEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.VentasMapper;
import org.example.erikiosco.repository.CajaRepository;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.PromocionesRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.example.erikiosco.services.VentasService;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class VentasServiceImpl implements VentasService {

    private final VentasRepository ventasRepository;
    private final UsuariosRepository usuariosRepository;
    private final ProductosRepository productosRepository;
    private final PromocionesRepository promocionesRepository;
    private final CajaRepository cajaRepository;
    private final VentasMapper ventasMapper;
    private final AuditoriaService auditoria;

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

        List<VentaRequestDto.ItemVenta> items = request.getItems() == null ? List.of() : request.getItems();
        List<VentaRequestDto.PromocionVendida> promosPedidas = request.getPromociones() == null ? List.of() : request.getPromociones();

        // promociones pedidas: tienen que existir y estar vigentes hoy
        Map<Long, PromocionEntity> promociones = new HashMap<>();
        for (VentaRequestDto.PromocionVendida pedida : promosPedidas) {
            PromocionEntity promo = promocionesRepository.findById(pedida.getPromocionId())
                    .orElseThrow(() -> new NotFoundException("No existe la promoción " + pedida.getPromocionId()));
            if (!promo.estaVigente(LocalDate.now())) {
                throw new BusinessException("La promoción " + promo.getNombre() + " no está vigente");
            }
            promociones.put(promo.getId(), promo);
        }

        Map<Long, ProductoEntity> productos = bloquearProductos(items, promociones.values());

        VentasEntity venta = new VentasEntity();
        venta.setFecha(LocalDateTime.now());
        venta.setMetodoPago(request.getMetodoPago());
        venta.setUsuario(usuario);
        venta.setCaja(caja);
        venta.setActivo(true);

        BigDecimal total = BigDecimal.ZERO;
        for (VentaRequestDto.ItemVenta item : items) {
            total = total.add(venderProducto(venta, productos.get(item.getProductoId()), item));
        }
        for (VentaRequestDto.PromocionVendida pedida : promosPedidas) {
            total = total.add(venderPromocion(venta, promociones.get(pedida.getPromocionId()), pedida.getCantidad(), productos));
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
            producto.setStockActual(producto.getStockActual().add(unidadesDelDetalle(detalle.getCantidad(), detalle.getUnidadesPorCaja())));
        }
        venta.setActivo(false);
        auditoria.registrar("ANULAR_VENTA", "Venta", venta.getId(),
                "Venta de " + org.example.erikiosco.util.Montos.formatear(venta.getTotal()) + " (" + venta.getMetodoPago() + ") del " + venta.getFecha().toLocalDate());

        return ventasMapper.toDTO(venta);
    }

    /**
     * Lee y bloquea todos los productos que toca la venta (sueltos y de promociones).
     * Siempre en orden de id, para que dos ventas simultáneas no se bloqueen entre sí.
     */
    private Map<Long, ProductoEntity> bloquearProductos(List<VentaRequestDto.ItemVenta> items, Iterable<PromocionEntity> promociones) {
        TreeSet<Long> ids = new TreeSet<>();
        items.forEach(i -> ids.add(i.getProductoId()));
        for (PromocionEntity promo : promociones) {
            promo.getProductos().forEach(pp -> ids.add(pp.getProducto().getId()));
        }
        Map<Long, ProductoEntity> productos = new HashMap<>();
        for (Long id : ids) {
            productos.put(id, productosRepository.findByIdParaActualizarStock(id)
                    .orElseThrow(() -> new NotFoundException("No existe el producto " + id)));
        }
        return productos;
    }

    /** Vende un producto suelto o una caja cerrada y devuelve lo que suma al total. */
    private BigDecimal venderProducto(VentasEntity venta, ProductoEntity producto, VentaRequestDto.ItemVenta item) {
        BigDecimal cantidad = item.getCantidad();

        if (!item.isPorCaja()) {
            descontarStock(producto, cantidad);
            // el precio sale de la BD, no del cliente, y queda congelado en el detalle
            BigDecimal subtotal = producto.getPrecio().multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
            venta.agregarDetalle(detalle(producto, cantidad, producto.getPrecio(), subtotal, null, null));
            return subtotal;
        }

        if (producto.getUnidadesPorCaja() == null || producto.getUnidadesPorCaja() < 2) {
            throw new BusinessException("El producto " + producto.getNombre() + " no está configurado para venderse por caja");
        }
        if (producto.getPrecioCaja() == null) {
            throw new BusinessException("El producto " + producto.getNombre() + " no tiene precio de caja");
        }
        if (cantidad.remainder(BigDecimal.ONE).signum() != 0) {
            throw new BusinessException("Las cajas se venden enteras");
        }

        BigDecimal unidades = cantidad.multiply(BigDecimal.valueOf(producto.getUnidadesPorCaja()));
        descontarStock(producto, unidades);
        BigDecimal subtotal = producto.getPrecioCaja().multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
        venta.agregarDetalle(detalle(producto, cantidad, producto.getPrecioCaja(), subtotal, null,
                producto.getUnidadesPorCaja()));
        return subtotal;
    }

    /** Las unidades de stock que ocupa un renglón: las cajas se multiplican por su tamaño. */
    private static BigDecimal unidadesDelDetalle(BigDecimal cantidad, Integer unidadesPorCaja) {
        return cantidad.multiply(BigDecimal.valueOf(unidadesPorCaja == null ? 1 : unidadesPorCaja));
    }

    private void descontarStock(ProductoEntity producto, BigDecimal cantidad) {
        if (!Boolean.TRUE.equals(producto.getActivo())) { // en la BD la columna admite NULL
            throw new BusinessException("El producto " + producto.getNombre() + " está inactivo");
        }
        if (producto.getStockActual().compareTo(cantidad) < 0) {
            throw new BusinessException("Stock insuficiente de " + producto.getNombre()
                    + " (disponible: " + producto.getStockActual().stripTrailingZeros().toPlainString() + ")");
        }
        producto.setStockActual(producto.getStockActual().subtract(cantidad));
    }

    /**
     * Agrega a la venta un renglón por cada producto de la promoción y descuenta su stock.
     * El precio promocional se reparte entre los renglones en proporción al precio regular de cada producto,
     * de modo que la suma de los renglones es exactamente precio de la promoción x cantidad.
     *
     * @return lo que suma la promoción al total de la venta
     */
    private BigDecimal venderPromocion(VentasEntity venta, PromocionEntity promo, int veces, Map<Long, ProductoEntity> productos) {
        BigDecimal cantidadPromos = BigDecimal.valueOf(veces);
        BigDecimal totalPromo = promo.getPrecio().multiply(cantidadPromos).setScale(2, RoundingMode.HALF_UP);

        // de menor a mayor peso: el resto del redondeo va al último renglón, que es el más grande
        List<PromocionProductoEntity> componentes = new ArrayList<>(promo.getProductos());
        componentes.sort(Comparator.comparing(c -> pesoRegular(c, productos)));
        BigDecimal pesoTotal = componentes.stream().map(c -> pesoRegular(c, productos)).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal repartido = BigDecimal.ZERO;
        for (int i = 0; i < componentes.size(); i++) {
            PromocionProductoEntity componente = componentes.get(i);
            ProductoEntity producto = productos.get(componente.getProducto().getId());
            BigDecimal cantidad = componente.getCantidad().multiply(cantidadPromos);
            descontarStock(producto, cantidad);

            BigDecimal subtotal;
            if (i == componentes.size() - 1) {
                subtotal = totalPromo.subtract(repartido);
            } else if (pesoTotal.signum() == 0) {
                subtotal = totalPromo.divide(BigDecimal.valueOf(componentes.size()), 2, RoundingMode.DOWN);
            } else {
                subtotal = totalPromo.multiply(pesoRegular(componente, productos)).divide(pesoTotal, 2, RoundingMode.DOWN);
            }
            repartido = repartido.add(subtotal);

            BigDecimal precioUnitario = subtotal.divide(cantidad, 2, RoundingMode.HALF_UP);
            venta.agregarDetalle(detalle(producto, cantidad, precioUnitario, subtotal, promo, null));
        }
        return totalPromo;
    }

    /** Cuánto "pesa" un producto dentro de la promoción: su precio regular por la cantidad que lleva. */
    private static BigDecimal pesoRegular(PromocionProductoEntity componente, Map<Long, ProductoEntity> productos) {
        return productos.get(componente.getProducto().getId()).getPrecio().multiply(componente.getCantidad());
    }

    private static DetalleVentasEntity detalle(ProductoEntity producto, BigDecimal cantidad, BigDecimal precioUnitario,
                                               BigDecimal subtotal, PromocionEntity promo, Integer unidadesPorCaja) {
        DetalleVentasEntity detalle = new DetalleVentasEntity();
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad.setScale(2, RoundingMode.HALF_UP));
        detalle.setUnidadesPorCaja(unidadesPorCaja);
        detalle.setPrecioUnitario(precioUnitario);
        detalle.setCostoUnitario(producto.getCosto());
        detalle.setTotal(subtotal);
        detalle.setPromocion(promo);
        return detalle;
    }

    private VentasEntity buscarVenta(Long id) {
        return ventasRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la venta " + id));
    }
}
