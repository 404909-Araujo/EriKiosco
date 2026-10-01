package org.example.erikiosco.repository;

import org.example.erikiosco.entity.VentasEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VentasRepository extends JpaRepository<VentasEntity, Long> {
    List<VentasEntity> findByActivoTrueOrderByFechaDesc();

    @Query("select v from VentasEntity v where v.activo = true and v.fecha >= :desde and v.fecha < :hasta order by v.fecha")
    List<VentasEntity> findActivasEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
