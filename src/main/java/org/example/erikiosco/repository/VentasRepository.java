package org.example.erikiosco.repository;

import org.example.erikiosco.entity.VentasEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VentasRepository extends JpaRepository<VentasEntity, Long> {
    List<VentasEntity> findByFecha(LocalDateTime fecha);
    List<VentasEntity> findByMetodoPago(String metodoPago);
}
