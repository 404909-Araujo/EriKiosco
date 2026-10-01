package org.example.erikiosco.services;

import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;

import java.util.List;


public interface UsuariosService {
    UsuariosDto findById(Long id);
    List<UsuariosDto> findAll();
    UsuariosDto create(UsuarioRegistroDto usuarioDto);
    UsuariosDto update(Long id, UsuariosDto usuarioDto);
    void desactivarUsuario(Long id);
    void activarUsuario(Long id);
    UsuarioLoginResponseDto login(UsuarioLoginDto loginDto);
}
