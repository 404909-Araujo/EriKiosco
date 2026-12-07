package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.ProductosMapper;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.services.ProductosService;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;


@Service
@RequiredArgsConstructor
public class ProductosServiceImpl implements ProductosService {

    private final ProductosRepository productosRepository;
    private final ProveedoresRepository proveedoresRepository;
    private final ProductosMapper productosMapper;
    private final AuditoriaService auditoria;

    @Override
    @Transactional
    public ProductosDto create(ProductosDto productoDto) {
        ProductoEntity p = new ProductoEntity();
        p.setActivo(true);
        copiarDatos(productoDto, p);
        return productosMapper.toDTO(productosRepository.save(p));
    }

    @Override
    @Transactional
    public ProductosDto update(Long id, ProductosDto productoDto) {
        ProductoEntity p = buscarProducto(id);
        java.math.BigDecimal precioAnterior = p.getPrecio();
        copiarDatos(productoDto, p);
        if (precioAnterior.compareTo(p.getPrecio()) != 0) {
            auditoria.registrar("CAMBIAR_PRECIO", "Producto", p.getId(),
                    p.getNombre() + ": " + org.example.erikiosco.util.Montos.formatear(precioAnterior) + " -> " + org.example.erikiosco.util.Montos.formatear(p.getPrecio()));
        }
        return productosMapper.toDTO(p);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductosDto> buscar(String texto, boolean soloActivos) {
        String filtro = texto == null || texto.isBlank() ? null : texto.trim();
        return productosRepository.buscar(filtro, soloActivos).stream().map(productosMapper::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductosDto findByCodigoBarras(String codigoBarras) {
        String codigo = codigoBarras.trim();
        // el lector puede escanear la unidad suelta o la caja cerrada
        return productosRepository.findByCodigoBarras(codigo)
                .or(() -> productosRepository.findByCodigoBarrasCaja(codigo))
                .map(productosMapper::toDTO)
                .orElseThrow(() -> new NotFoundException("No hay ningún producto con el código " + codigoBarras));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductosDto findById(Long id) {
        return productosMapper.toDTO(buscarProducto(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductosDto> findConStockBajo() {
        return productosRepository.findConStockBajo().stream().map(productosMapper::toDTO).toList();
    }

    @Override
    @Transactional
    public void activar(Long id) {
        buscarProducto(id).setActivo(true);
    }

    @Override
    @Transactional
    public void desactivar(Long id) {
        buscarProducto(id).setActivo(false);
    }

    private void copiarDatos(ProductosDto dto, ProductoEntity p) {
        ProveedoresEntity proveedor = proveedoresRepository.findById(dto.getIdProveedor())
                .orElseThrow(() -> new NotFoundException("No existe el proveedor " + dto.getIdProveedor()));
        boolean cambiaProveedor = p.getProveedor() == null || !p.getProveedor().getId().equals(proveedor.getId());
        if (cambiaProveedor && !proveedor.getActivo()) {
            throw new BusinessException("El proveedor " + proveedor.getNombre() + " está inactivo");
        }
        String codigo = limpiar(dto.getCodigoBarras());
        String codigoCaja = limpiar(dto.getCodigoBarrasCaja());
        Integer unidadesPorCaja = dto.getUnidadesPorCaja();

        if (unidadesPorCaja == null) {
            if (dto.getPrecioCaja() != null || codigoCaja != null) {
                throw new BusinessException("Para vender por caja indicá cuántas unidades trae");
            }
        } else {
            if (unidadesPorCaja < 2) {
                throw new BusinessException("Una caja tiene que traer al menos 2 unidades");
            }
            if (dto.getPrecioCaja() == null || dto.getPrecioCaja().signum() <= 0) {
                throw new BusinessException("Falta el precio de la caja de " + dto.getNombre());
            }
        }
        if (codigo != null) {
            validarCodigoUnico(codigo, p);
        }
        if (codigoCaja != null) {
            if (codigoCaja.equals(codigo)) {
                throw new BusinessException("El código de la caja no puede ser igual al de la unidad");
            }
            validarCodigoUnico(codigoCaja, p);
        }

        p.setNombre(dto.getNombre().trim());
        p.setCategoria(dto.getCategoria().trim());
        p.setCodigoBarras(codigo);
        p.setPrecio(dto.getPrecio().setScale(2, RoundingMode.HALF_UP));
        p.setCosto(dto.getCosto() == null ? null : dto.getCosto().setScale(2, RoundingMode.HALF_UP));
        p.setUnidadesPorCaja(unidadesPorCaja);
        p.setPrecioCaja(unidadesPorCaja == null ? null : dto.getPrecioCaja().setScale(2, RoundingMode.HALF_UP));
        p.setCodigoBarrasCaja(codigoCaja);
        p.setStockActual(dto.getStockActual().setScale(2, RoundingMode.HALF_UP));
        p.setStockMinimo(dto.getStockMinimo().setScale(2, RoundingMode.HALF_UP));
        p.setProveedor(proveedor);
    }

    /** Un código no puede repetirse, ni como código de unidad ni como código de caja. */
    private void validarCodigoUnico(String codigo, ProductoEntity actual) {
        productosRepository.findByCodigoBarras(codigo)
                .filter(otro -> !otro.getId().equals(actual.getId()))
                .ifPresent(otro -> {
                    throw new BusinessException("El código " + codigo + " ya lo tiene el producto " + otro.getNombre());
                });
        productosRepository.findByCodigoBarrasCaja(codigo)
                .filter(otro -> !otro.getId().equals(actual.getId()))
                .ifPresent(otro -> {
                    throw new BusinessException("El código " + codigo + " ya lo usa la caja del producto " + otro.getNombre());
                });
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private ProductoEntity buscarProducto(Long id) {
        return productosRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el producto " + id));
    }
}
