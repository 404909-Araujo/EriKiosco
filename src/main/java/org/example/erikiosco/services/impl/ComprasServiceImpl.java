package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.mappers.ComprasMapper;
import org.example.erikiosco.repository.ComprasRepository;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.ComprasService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ComprasServiceImpl implements ComprasService {

    @Autowired
    private ComprasRepository comprasRepository;
    @Autowired
    private ProveedoresRepository proveedoresRepository;
    @Autowired
    private UsuariosRepository usuariosRepository;
    @Autowired
    private ComprasMapper comprasMappers;

    @Override
    public List<ComprasDto> findAll() {
        return comprasRepository.findByActivoTrue()
                .stream().map(comprasMappers::toDTO).toList();
    }

    @Override
    public Optional<ComprasDto> findById(Long id) {
        return comprasRepository.findById(id)
                .map(comprasMappers::toDTO);
    }

    @Override
    public List<ComprasDto> findByFecha(LocalDate fecha) {

        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.plusDays(1).atStartOfDay();

        return comprasRepository.findByFechaBetween(desde,hasta)
                .stream().map(comprasMappers::toDTO).toList();
    }

    @Override
    public ComprasDto create(ComprasDto comprasDto) {

        ProveedoresEntity proveedor = proveedoresRepository.findById(comprasDto.getProveedorId()).orElseThrow(() -> new IllegalArgumentException("No existe el proveedor"));
        UsuariosEntity user = usuariosRepository.findById(comprasDto.getProveedorId()).orElseThrow(() -> new IllegalArgumentException("No existe el usuario"));

        ComprasEntity c = new ComprasEntity();
        c.setId(comprasDto.getId());
        c.setFecha(LocalDateTime.now());
        c.setTotal(comprasDto.getTotal());
        c.setProveedor(proveedor);
        c.setUsuario(user);
        c.setActivo(comprasDto.getActivo());

        ComprasEntity g = comprasRepository.save(c);

        ComprasDto a = new ComprasDto();
        a.setId(g.getId());
        a.setFecha(c.getFecha());
        a.setTotal(g.getTotal());
        a.setProveedorId(g.getProveedor().getId());
        a.setUsuarioId(g.getUsuario().getId());
        a.setActivo(g.getActivo());

        return a;
    }

    @Override
    public ComprasDto update(Long id, ComprasDto comprasDto) {
        Optional<ComprasEntity> c = comprasRepository.findById(id);
        if(c.isEmpty())return null;

        ProveedoresEntity proveedor = proveedoresRepository.findById(comprasDto.getProveedorId()).orElseThrow(() -> new IllegalArgumentException("No existe el proveedor"));
        UsuariosEntity user = usuariosRepository.findById(comprasDto.getUsuarioId()).orElseThrow(() -> new IllegalArgumentException("No existe el usuario"));

        ComprasEntity c1 = c.get();
        c1.setFecha(LocalDateTime.now());
        c1.setTotal(comprasDto.getTotal());
        c1.setProveedor(proveedor);
        c1.setUsuario(user);
        c1.setActivo(comprasDto.getActivo());

        ComprasEntity g = comprasRepository.save(c1);

        return comprasMappers.toDTO(g);

    }

    @Override
    public Boolean delete(Long id) {
        Optional<ComprasEntity> compraOpt = comprasRepository.findById(id);
        if (compraOpt.isEmpty()) {
            return false; // No existe
        }

        ComprasEntity compra = compraOpt.get();
        if (!compra.getActivo()) {
            return false; // Ya estaba inactiva
        }

        compra.setActivo(false);
        comprasRepository.save(compra);
        return true; // Se desactivó correctamente
    }

}
