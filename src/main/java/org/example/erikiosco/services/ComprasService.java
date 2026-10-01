package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.entity.ComprasEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ComprasService {
    List<ComprasDto> findAll();
    Optional<ComprasDto> findById(Long id);
    List<ComprasDto> findByFecha(LocalDate fecha); // varias compras pueden compartir fecha
    ComprasDto create(ComprasDto comprasDto);
    ComprasDto update(Long id, ComprasDto comprasDto);
    Boolean delete(Long id);
}
