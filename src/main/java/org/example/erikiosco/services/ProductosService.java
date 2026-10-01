package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.entity.ProductoEntity;

import java.util.List;
import java.util.Optional;

public interface ProductosService {
    ProductosDto create(ProductosDto productoDto);
    ProductosDto update(Long id, ProductosDto productoDto);
    Boolean delete(Long id);
    List<ProductosDto> findAll();
    Optional<ProductosDto> findById(Long id);

}
