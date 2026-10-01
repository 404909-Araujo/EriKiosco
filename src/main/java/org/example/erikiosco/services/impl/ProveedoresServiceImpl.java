package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.ProveedoresDto;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.mappers.ProveedoresMapper;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.services.ProveedoresServices;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProveedoresServiceImpl implements ProveedoresServices {

    @Autowired
    private ProveedoresRepository proveedoresRepository;

    @Autowired
    private ProveedoresMapper proveedoresMappers;


    @Override
    public Optional<ProveedoresDto> findById(Long id) {
        return proveedoresRepository.findById(id)
                .map(proveedoresMappers::toDTO);
    }

    @Override
    public List<ProveedoresDto> findAll() {
        return proveedoresRepository.findAll().stream()
                .map(proveedoresMappers::toDTO).toList();
                /*los mapeos se pueden hacer con ModelMapper pero no puedo meter la dependecia, tambien se podrian hacer a mano asi:
                .map( e -> {
                    ProveedoresDto proveedoresDto = new ProveedoresDto();
                    proveedoresDto.setId(e.getId());
                    proveedoresDto.setNombre(e.getNombre());
                    proveedoresDto.setTelefono(e.getTelefono());
                    proveedoresDto.setEmail(e.getEmail());
                    proveedoresDto.setDireccion(e.getDireccion());
                    proveedoresDto.setActivo(e.getActivo());
                    return proveedoresDto;
                }).toList();*/
    }

    @Override
    public ProveedoresDto create(ProveedoresDto proveedorDto) {

        //asi se haria con el mapper que hice
        // ProveedoresEntity p = proveedoresMapper.toEntity(proveedorDto);

        ProveedoresEntity p = new ProveedoresEntity();
        p.setNombre(proveedorDto.getNombre());
        p.setTelefono(proveedorDto.getTelefono());
        p.setEmail(proveedorDto.getEmail());
        p.setDireccion(proveedorDto.getDireccion());
        p.setActivo(proveedorDto.getActivo());

        ProveedoresEntity guardado = proveedoresRepository.save(p);

        //asi tambien seria con el mapper
        // return proveedoresMapper.toDTO(guardado);

        ProveedoresDto r = new ProveedoresDto();
        r.setId(guardado.getId());
        r.setNombre(guardado.getNombre());
        r.setTelefono(guardado.getTelefono());
        r.setEmail(guardado.getEmail());
        r.setDireccion(guardado.getDireccion());
        r.setActivo(guardado.getActivo());

        return r;
    }

    @Override
    public ProveedoresDto update(Long id, ProveedoresDto proveedorDto) {
        Optional<ProveedoresEntity> p = proveedoresRepository.findById(id);
        if(p.isEmpty())return null;
        ProveedoresEntity prove= p.get();
        prove.setNombre(proveedorDto.getNombre());
        prove.setTelefono(proveedorDto.getTelefono());
        prove.setEmail(proveedorDto.getEmail());
        prove.setDireccion(proveedorDto.getDireccion());
        prove.setActivo(proveedorDto.getActivo());

        ProveedoresEntity guardado = proveedoresRepository.save(prove);

        return proveedoresMappers.toDTO(guardado);
    }

    @Override
    public boolean desactivarProveedor(Long id) {
        Optional<ProveedoresEntity> p = proveedoresRepository.findById(id);
        if(p.isEmpty()) return false;

        ProveedoresEntity pD = p.get();
        pD.setActivo(false);
        proveedoresRepository.save(pD);
        return true;

    }

    @Override
    public boolean activarProveedor(Long id) {
        Optional<ProveedoresEntity> p = proveedoresRepository.findById(id);
        if(p.isEmpty()) return false;

        ProveedoresEntity pA = p.get();
        pA.setActivo(true);
        proveedoresRepository.save(pA);
        return true;
    }
}
