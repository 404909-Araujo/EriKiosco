package org.example.erikiosco.repository;

import org.example.erikiosco.entity.AjusteStockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AjustesStockRepository extends JpaRepository<AjusteStockEntity, Long> {

    @Query("""
            select a from AjusteStockEntity a join fetch a.producto join fetch a.usuario
            where a.activo = true and a.fecha >= :desde and a.fecha < :hasta
            order by a.fecha desc, a.id desc
            """)
    List<AjusteStockEntity> findActivosEntre(@Param("desde") LocalDateTime desde,
                                             @Param("hasta") LocalDateTime hasta);
}
