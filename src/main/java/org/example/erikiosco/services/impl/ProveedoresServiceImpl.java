package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProveedoresDto;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.ProveedoresMapper;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.services.ProveedoresServices;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProveedoresServiceImpl implements ProveedoresServices {

    private final ProveedoresRepository proveedoresRepository;
    private final ProveedoresMapper proveedoresMappers;

    @Override
    @Transactional(readOnly = true)
    public ProveedoresDto findById(Long id) {
        return proveedoresMappers.toDTO(buscarProveedor(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedoresDto> findAll() {
        return proveedoresRepository.findAll().stream()
                .map(proveedoresMappers::toDTO).toList();
    }

    @Override
    @Transactional
    public ProveedoresDto create(ProveedoresDto proveedorDto) {
        ProveedoresEntity p = new ProveedoresEntity();
        p.setActivo(true);
        copiarDatos(proveedorDto, p);
        return proveedoresMappers.toDTO(proveedoresRepository.save(p));
    }

    @Override
    @Transactional
    public ProveedoresDto update(Long id, ProveedoresDto proveedorDto) {
        ProveedoresEntity p = buscarProveedor(id);
        copiarDatos(proveedorDto, p);
        return proveedoresMappers.toDTO(p);
    }

    @Override
    @Transactional
    public void desactivarProveedor(Long id) {
        buscarProveedor(id).setActivo(false);
    }

    @Override
    @Transactional
    public void activarProveedor(Long id) {
        buscarProveedor(id).setActivo(true);
    }

    private void copiarDatos(ProveedoresDto dto, ProveedoresEntity p) {
        p.setNombre(dto.getNombre().trim());
        p.setTelefono(dto.getTelefono().trim());
        p.setEmail(dto.getEmail() == null ? null : dto.getEmail().trim());
        p.setDireccion(dto.getDireccion());
    }

    private ProveedoresEntity buscarProveedor(Long id) {
        return proveedoresRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el proveedor " + id));
    }
}
