package org.example.erikiosco.repository;

import org.example.erikiosco.entity.PromocionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PromocionesRepository extends JpaRepository<PromocionEntity, Long> {
    List<PromocionEntity> findAllByOrderByNombreAsc();
    Optional<PromocionEntity> findByNombreIgnoreCase(String nombre);
}
