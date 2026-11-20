package org.example.erikiosco.repository;

import org.example.erikiosco.entity.AuditoriaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditoriaRepository extends JpaRepository<AuditoriaEntity, Long> {

    @Query("""
            select a from AuditoriaEntity a left join fetch a.usuario
            where a.fecha >= :desde and a.fecha < :hasta
            order by a.fecha desc, a.id desc""")
    List<AuditoriaEntity> entre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta, Pageable limite);
}
