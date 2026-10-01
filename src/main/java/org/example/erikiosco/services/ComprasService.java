package org.example.erikiosco.services;

import org.example.erikiosco.DTO.CompraRequestDto;
import org.example.erikiosco.DTO.ComprasDto;

import java.time.LocalDate;
import java.util.List;

public interface ComprasService {
    List<ComprasDto> findAll();
    ComprasDto findById(Long id);
    List<ComprasDto> findByFecha(LocalDate fecha); // varias compras pueden compartir fecha
    /** Registra la compra y suma al stock lo que entró. */
    ComprasDto create(CompraRequestDto compra, Long usuarioId);
    /** Anula la compra y descuenta del stock lo que había entrado. */
    ComprasDto anular(Long id);
}
