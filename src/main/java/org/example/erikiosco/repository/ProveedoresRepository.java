package org.example.erikiosco.repository;

import org.example.erikiosco.entity.ProveedoresEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProveedoresRepository extends JpaRepository<ProveedoresEntity, Long> {
    ProveedoresEntity findByNombre(String nombre);
    ProveedoresEntity findByEmail(String email);
    List<ProveedoresEntity> findByActivoTrue();   // solo proveedores activos
    List<ProveedoresEntity> findByActivoFalse();  // solo proveedores inactivos

}
