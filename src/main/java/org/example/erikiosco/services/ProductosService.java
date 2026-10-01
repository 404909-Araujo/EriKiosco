package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ProductosDto;

import java.util.List;

public interface ProductosService {
    ProductosDto create(ProductosDto productoDto);
    ProductosDto update(Long id, ProductosDto productoDto);
    /** Lista productos; {@code texto} filtra por nombre o categoría (puede ser null). */
    List<ProductosDto> buscar(String texto, boolean soloActivos);
    ProductosDto findByCodigoBarras(String codigoBarras);
    ProductosDto findById(Long id);
    /** Productos activos cuyo stock actual llegó al mínimo o está por debajo. */
    List<ProductosDto> findConStockBajo();
    void activar(Long id);
    void desactivar(Long id);
}
