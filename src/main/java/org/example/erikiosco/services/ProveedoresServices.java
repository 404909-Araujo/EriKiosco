package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ProveedoresDto;

import java.util.List;

public interface ProveedoresServices {
    ProveedoresDto findById(Long id);
    List<ProveedoresDto> findAll();
    ProveedoresDto create(ProveedoresDto proveedorDto);
    ProveedoresDto update(Long id, ProveedoresDto proveedorDto);
    void desactivarProveedor(Long id);
    void activarProveedor(Long id);
}
