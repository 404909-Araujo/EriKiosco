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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
@RequiredArgsConstructor
public class ProductosServiceImpl implements ProductosService {

    private final ProductosRepository productosRepository;
    private final ProveedoresRepository proveedoresRepository;
    private final ProductosMapper productosMapper;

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
        copiarDatos(productoDto, p);
        return productosMapper.toDTO(p);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductosDto> findAll() {
        return productosRepository.findAll().stream().map(productosMapper::toDTO).toList();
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
        p.setNombre(dto.getNombre().trim());
        p.setCategoria(dto.getCategoria().trim());
        p.setPrecio(dto.getPrecio());
        p.setStockActual(dto.getStockActual());
        p.setStockMinimo(dto.getStockMinimo());
        p.setProveedor(proveedor);
    }

    private ProductoEntity buscarProducto(Long id) {
        return productosRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el producto " + id));
    }
}
