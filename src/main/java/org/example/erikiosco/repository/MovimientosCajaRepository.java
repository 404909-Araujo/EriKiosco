package org.example.erikiosco.repository;

import org.example.erikiosco.entity.MovimientoCajaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovimientosCajaRepository extends JpaRepository<MovimientoCajaEntity, Long> {

    @Query("select m from MovimientoCajaEntity m join fetch m.usuario where m.caja.id = :cajaId order by m.fecha, m.id")
    List<MovimientoCajaEntity> deLaCaja(@Param("cajaId") Long cajaId);
}
