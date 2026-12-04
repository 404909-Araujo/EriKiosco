package org.example.erikiosco.repository;

import org.example.erikiosco.entity.Rol;
import org.example.erikiosco.entity.UsuariosEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuariosRepository extends JpaRepository<UsuariosEntity, Long> {
    Optional<UsuariosEntity> findByNombre(String nombre);
    boolean existsByNombre(String nombre);
    List<UsuariosEntity> findByRol(Rol rol);
    long countByRolAndActivoTrue(Rol rol);
    long countByActivoFalse();
    List<UsuariosEntity> findByActivoTrue();
}
