package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.entity.VentasEntity;
import org.example.erikiosco.mappers.VentasMapper;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.example.erikiosco.services.VentasService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class VentasServiceImpl implements VentasService {


    @Autowired
    private VentasRepository ventasRepository;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private VentasMapper ventasMapper;

    @Override
    public Optional<VentasDto> findById(Long id) {
        return ventasRepository.findById(id).map(ventasMapper::toDTO);
    }

    @Override
    public List<VentasDto> findAll() {
        return ventasRepository.findAll().stream().map(ventasMapper::toDTO).toList();
    }

    @Override
    public VentasDto create(VentasDto ventasDto) {

        UsuariosEntity U = usuariosRepository.findById(ventasDto.getUsuarioId()).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        VentasEntity v = new VentasEntity();
        v.setFecha(ventasDto.getFecha());
        v.setTotal(ventasDto.getTotal());
        v.setMetodoPago(ventasDto.getMetodoPago());
        v.setUsuario(U);

        VentasEntity s = ventasRepository.save(v);

        VentasDto vd = new VentasDto();
        vd.setId(s.getId());
        vd.setFecha(s.getFecha());
        vd.setTotal(s.getTotal());
        vd.setMetodoPago(s.getMetodoPago());
        vd.setUsuarioId(s.getUsuario().getId());
        return vd;
    }

    @Override
    public VentasDto update(Long id, VentasDto ventasDto) {
        Optional<VentasEntity> ventas = ventasRepository.findById(id);
        if (ventas.isEmpty()) {
            return null;
        }

        UsuariosEntity U = usuariosRepository.findById(ventasDto.getUsuarioId()).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        VentasEntity ventasEntity = ventas.get();
        ventasEntity.setFecha(ventasDto.getFecha());
        ventasEntity.setTotal(ventasDto.getTotal());
        ventasEntity.setMetodoPago(ventasDto.getMetodoPago());
        ventasEntity.setUsuario(U);

        //todo: agegar logica de activacion y desactivacion de producto (avtivo o inactivo)
        return null;
    }

    @Override
    public void delete(Long id) {

    }
}
