package org.example.erikiosco.services;

import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.VentasEntity;

import java.util.List;
import java.util.Optional;


public interface VentasService {
    Optional<VentasDto> findById(Long id);
    List<VentasDto> findAll();
    VentasDto create(VentasDto ventasDto);
    VentasDto update(Long id, VentasDto ventasDto);
    void delete(Long id);
}
