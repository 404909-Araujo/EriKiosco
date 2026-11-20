package org.example.erikiosco.repository;

import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ComprasRepository extends JpaRepository<ComprasEntity, Long> {
    List<ComprasEntity> findByProveedor(ProveedoresEntity proveedor);
    List<ComprasEntity> findByActivoTrueOrderByFechaDesc();
    java.util.Optional<ComprasEntity> findByMovimientoCaja_Id(Long movimientoId);

    @Query("select c from ComprasEntity c where c.activo = true and c.fecha >= :desde and c.fecha < :hasta order by c.fecha")
    List<ComprasEntity> findActivasEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
