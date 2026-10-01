package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.mappers.UsuariosMapper;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UsuariosServiceImpl implements UsuariosService {

    @Autowired
    private UsuariosRepository usuariosRepository;
    @Autowired
    private UsuariosMapper usuariosMapper;



    @Override
    public Optional<UsuariosDto> findById(Long id) {
        return usuariosRepository.findById(id).map(usuariosMapper::toDTO);
    }

    @Override
    public List<UsuariosDto> findAll() {
        return usuariosRepository.findAll().stream().map(usuariosMapper::toDTO).collect(Collectors.toList());
    }

    @Override
    public UsuariosDto create(UsuarioRegistroDto usuarioDto) {
        UsuariosEntity user = new UsuariosEntity();
        user.setNombre(usuarioDto.getNombre());
        user.setRol(usuarioDto.getRol());
        user.setActivo(true);
        user.setContrasena(usuarioDto.getContrasena());

        UsuariosEntity usuarioG = usuariosRepository.save(user);

        UsuariosDto r = new UsuariosDto();
        r.setId(usuarioG.getId());
        r.setNombre(usuarioDto.getNombre());
        r.setRol(usuarioDto.getRol());
        r.setActivo(usuarioG.getActivo());
        return r;
    }

    @Override
    public UsuariosDto update(Long id, UsuariosDto usuarioDto) {
        Optional<UsuariosEntity> usuario = usuariosRepository.findById(id);
        if (usuario.isEmpty()) {
            return null;
        }
        UsuariosEntity user = usuario.get();
        user.setNombre(usuarioDto.getNombre());
        user.setRol(usuarioDto.getRol());
        user.setActivo(usuarioDto.getActivo());

        UsuariosEntity usuarioG = usuariosRepository.save(user);

        return usuariosMapper.toDTO(usuarioG);
    }

    @Override
    public boolean desactivarUsuario(Long id) {
        Optional<UsuariosEntity> optional = usuariosRepository.findById(id);
        if (optional.isEmpty()) return false;
        UsuariosEntity u = optional.get();
        u.setActivo(false);
        usuariosRepository.save(u);
        return true;
    }

    @Override
    public boolean activarUsuario(Long id) {
        Optional<UsuariosEntity> optional = usuariosRepository.findById(id);
        if (optional.isEmpty()) return false;
        UsuariosEntity u = optional.get();
        u.setActivo(true);
        usuariosRepository.save(u);
        return true;
    }

    @Override
    public UsuarioLoginResponseDto login(UsuarioLoginDto loginDto) {
        UsuarioLoginResponseDto response = new UsuarioLoginResponseDto();

        Optional<UsuariosEntity> optional = usuariosRepository.findByNombre(loginDto.getNombre());
        if (optional.isEmpty()) {
            response.setMensaje("Usuario no encontrado");
            return response;
        };

        UsuariosEntity u = optional.get();
        if(!u.getContrasena().equals(loginDto.getContrasena())){
            response.setMensaje("Contraseña incorrecta");
            return response;
        }

        if(!u.getActivo()){
            response.setMensaje("Usuario inactivo");
            return response;
        }
        response.setId(u.getId());
        response.setNombre(u.getNombre());
        response.setRol(u.getRol());
        response.setMensaje("Login Exitoso");
        return response;
    }
}
