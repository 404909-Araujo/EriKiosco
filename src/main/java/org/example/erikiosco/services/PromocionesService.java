package org.example.erikiosco.services;

import org.example.erikiosco.DTO.PromocionDto;
import org.example.erikiosco.DTO.PromocionRequestDto;

import java.util.List;

public interface PromocionesService {
    /** Con {@code soloVigentes}, solo las que se pueden vender hoy (activas y dentro de sus fechas). */
    List<PromocionDto> listar(boolean soloVigentes);
    PromocionDto findById(Long id);
    PromocionDto create(PromocionRequestDto dto);
    PromocionDto update(Long id, PromocionRequestDto dto);
    void activar(Long id);
    void desactivar(Long id);
}
