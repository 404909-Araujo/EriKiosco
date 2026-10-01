package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.mappers.ProductosMapper;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.services.ProductosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;


@Service
public class ProductosServiceImpl implements ProductosService {


    @Autowired
    private ProductosRepository productosRepository;
    @Autowired
    private ProveedoresRepository proveedoresRepository;
    @Autowired
    private ProductosMapper productosMapper;

    @Override
    public ProductosDto create(ProductosDto productoDto) {

        //si el proveedor existe
        ProveedoresEntity proveedor = proveedoresRepository.findById(productoDto.getIdProveedor()).orElseThrow(() -> new IllegalArgumentException("No existe el proveedor"));

        //1)SIN MODEL MAPPER:
        ProductoEntity p = new ProductoEntity();
        p.setNombre(productoDto.getNombre());
        p.setCategoria(productoDto.getCategoria());
        p.setPrecio(productoDto.getPrecio());
        p.setStockActual(productoDto.getStockActual());
        p.setStockMinimo(productoDto.getStockMinimo());
        p.setActivo(productoDto.getActivo());
        p.setProveedor(proveedor);

        //2) guardar
        ProductoEntity guardado = productosRepository.save(p);

        //dto respuesta
        ProductosDto r = new ProductosDto();
        r.setId(guardado.getId());
        r.setNombre(guardado.getNombre());
        r.setCategoria(guardado.getCategoria());
        r.setPrecio(guardado.getPrecio());
        r.setStockActual(guardado.getStockActual());
        r.setStockMinimo(guardado.getStockMinimo());
        r.setActivo(guardado.getActivo());
        r.setIdProveedor(guardado.getProveedor().getId());

        return r;
    }

    @Override
    public ProductosDto update(Long id, ProductosDto productoDto) {
        Optional<ProductoEntity> producto = productosRepository.findById(id);
        if(producto.isEmpty()) return null;

        ProveedoresEntity proveedor = proveedoresRepository.findById(productoDto.getIdProveedor()).orElseThrow(() -> new IllegalArgumentException("No existe el proveedor"));

        ProductoEntity p = producto.get();
        p.setNombre(productoDto.getNombre());
        p.setCategoria(productoDto.getCategoria());
        p.setPrecio(productoDto.getPrecio());
        p.setStockActual(productoDto.getStockActual());
        p.setStockMinimo(productoDto.getStockMinimo());
        p.setActivo(productoDto.getActivo());
        p.setProveedor(proveedor);

        ProductoEntity guardado = productosRepository.save(p);

        return productosMapper.toDTO(guardado);
    }

    @Override
    public Boolean delete(Long id) {
        Optional<ProductoEntity> producto = productosRepository.findById(id);
        if(producto.isEmpty()) {
            return false;
        }

        ProductoEntity p = producto.get();
        //todo: agegar logica de activacion y desactivacion de producto (avtivo o inactivo)

        return null;
    }

    @Override
    public List<ProductosDto> findAll() {
        return productosRepository.findAll().stream().map(productosMapper::toDTO).toList();
    }

    @Override
    public Optional<ProductosDto> findById(Long id) {
        return productosRepository.findById(id).map(productosMapper::toDTO);
    }
}

