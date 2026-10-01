package org.example.erikiosco.services;

import org.example.erikiosco.DTO.VentaRequestDto;
import org.example.erikiosco.DTO.VentasDto;

import java.time.LocalDate;
import java.util.List;


public interface VentasService {
    List<VentasDto> findAll();
    VentasDto findById(Long id);
    List<VentasDto> findByFecha(LocalDate fecha);
    /** Registra la venta, descuenta el stock y calcula el total con los precios actuales. */
    VentasDto create(VentaRequestDto venta, Long usuarioId);
    /** Anula la venta y devuelve el stock de sus productos. */
    VentasDto anular(Long id);
}
