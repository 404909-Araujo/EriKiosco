package org.example.erikiosco.services;

import org.example.erikiosco.DTO.CambioContrasenaDto;
import org.example.erikiosco.DTO.RecuperacionAdminDto;
import org.example.erikiosco.DTO.RecuperacionDto;
import org.example.erikiosco.DTO.CodigoRecuperacionDto;
import org.example.erikiosco.DTO.PrimerAdminDto;
import org.example.erikiosco.DTO.SolicitudCuentaDto;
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
    /** Sin sesión: dice si la base está vacía y hace falta crear el primer ADMIN. */
    boolean requiereAdminInicial();
    /** Sin sesión: crea el primer ADMIN (solo si no hay ningún usuario) y devuelve la sesión iniciada. */
    UsuarioLoginResponseDto crearAdminInicial(PrimerAdminDto dto);
    /** Sin sesión: pide una cuenta de cajero. Queda inactiva hasta que un ADMIN la active. */
    String solicitarCuenta(SolicitudCuentaDto dto);
    /** El propio usuario cambia su contraseña: tiene que mandar la actual. */
    void cambiarContrasena(Long id, CambioContrasenaDto dto);
    /** Un ADMIN le pone una contraseña nueva a otro usuario (por ejemplo, si se la olvidó). */
    void resetearContrasena(Long id, CambioContrasenaDto dto);
    /** Un ADMIN genera un código de un solo uso para que ese usuario recupere su contraseña. */
    CodigoRecuperacionDto generarCodigoRecuperacion(Long id);
    /** Sin sesión: el usuario cambia su contraseña con un código de recuperación válido. */
    void recuperarContrasena(RecuperacionDto dto);
    /** Sin sesión: resetea la contraseña de un ADMIN con la clave maestra del servidor. */
    void recuperarAdmin(RecuperacionAdminDto dto);
}
