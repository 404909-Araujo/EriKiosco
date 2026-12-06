package org.example.erikiosco.repository;

import org.example.erikiosco.entity.MovimientoCajaEntity;
import org.example.erikiosco.entity.TipoMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MovimientosCajaRepository extends JpaRepository<MovimientoCajaEntity, Long> {

    @Query("select m from MovimientoCajaEntity m join fetch m.usuario where m.caja.id = :cajaId order by m.fecha, m.id")
    List<MovimientoCajaEntity> deLaCaja(@Param("cajaId") Long cajaId);

    /** Suma de los movimientos activos del tipo indicado en el período (fecha desde inclusive, hasta exclusive). */
    @Query("""
            select coalesce(sum(m.monto), 0) from MovimientoCajaEntity m
            where m.tipo = :tipo and m.activo = true and m.fecha >= :desde and m.fecha < :hasta
            """)
    BigDecimal totalActivoEntre(@Param("tipo") TipoMovimiento tipo,
                                @Param("desde") LocalDateTime desde,
                                @Param("hasta") LocalDateTime hasta);
}
