package org.example.erikiosco.repository;

import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductosRepository extends JpaRepository<ProductoEntity, Long> {
    ProductoEntity findByNombre(String nombre);
    List<ProductoEntity> findByProveedor(ProveedoresEntity proveedor);
    List<ProductoEntity> findByPrecio(BigDecimal precio);
}