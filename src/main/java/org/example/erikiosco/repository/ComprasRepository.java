package org.example.erikiosco.repository;

import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ComprasRepository extends JpaRepository<ComprasEntity, Long> {
    List<ComprasEntity> findByFecha(LocalDateTime fecha);
    List<ComprasEntity> findByProveedor(ProveedoresEntity proveedor);
    List<ComprasEntity> findByActivoTrue();
    List<ComprasEntity> findByFechaBetween(LocalDateTime desde, LocalDateTime hasta);


}