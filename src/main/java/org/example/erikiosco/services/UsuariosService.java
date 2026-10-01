package org.example.erikiosco.services;

import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.entity.UsuariosEntity;

import java.util.List;
import java.util.Optional;


public interface UsuariosService {
    Optional<UsuariosDto> findById(Long id);
    List<UsuariosDto> findAll();
    UsuariosDto create(UsuarioRegistroDto usuarioDto);
    UsuariosDto update(Long id, UsuariosDto usuarioDto);
    boolean desactivarUsuario(Long id);
    boolean activarUsuario(Long id);
    UsuarioLoginResponseDto login(UsuarioLoginDto loginDto);

}
