package org.example.erikiosco.services;

import org.example.erikiosco.DTO.CambioContrasenaDto;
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
    /** El propio usuario cambia su contraseña: tiene que mandar la actual. */
    void cambiarContrasena(Long id, CambioContrasenaDto dto);
    /** Un ADMIN le pone una contraseña nueva a otro usuario (por ejemplo, si se la olvidó). */
    void resetearContrasena(Long id, CambioContrasenaDto dto);
}
