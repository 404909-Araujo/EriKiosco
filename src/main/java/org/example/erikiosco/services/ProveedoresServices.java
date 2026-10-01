package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ProveedoresDto;
import org.example.erikiosco.entity.ProveedoresEntity;

import java.util.List;
import java.util.Optional;

public interface ProveedoresServices {
    Optional<ProveedoresDto> findById(Long id);
    List<ProveedoresDto> findAll();
    ProveedoresDto create(ProveedoresDto proveedorDto);
    ProveedoresDto update(Long id, ProveedoresDto proveedorDto);
    boolean desactivarProveedor(Long id);
    boolean activarProveedor(Long id);
}
