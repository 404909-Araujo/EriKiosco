package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.CambioContrasenaDto;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.security.UsuarioActual;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuariosController {

    private final UsuariosService usuariosService;
    private final org.example.erikiosco.security.IntentosDeLogin intentosDeLogin;

    /**
     * Público. 200 con el token y los datos del usuario, 401 si las credenciales no son válidas,
     * o 429 si hubo demasiados intentos fallidos seguidos (de ese usuario o de esa IP).
     */
    @PostMapping("/login")
    public UsuarioLoginResponseDto login(@Valid @RequestBody UsuarioLoginDto usuariosDto,
                                         jakarta.servlet.http.HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        intentosDeLogin.verificar(usuariosDto.getNombre(), ip);
        try {
            UsuarioLoginResponseDto respuesta = usuariosService.login(usuariosDto);
            intentosDeLogin.exito(usuariosDto.getNombre());
            return respuesta;
        } catch (org.example.erikiosco.exception.UnauthorizedException e) {
            intentosDeLogin.fallo(usuariosDto.getNombre(), ip);
            throw e;
        }
    }

    /** Datos del usuario logueado. */
    @GetMapping("/me")
    public UsuariosDto yo(@AuthenticationPrincipal Jwt jwt) {
        return usuariosService.findById(UsuarioActual.id(jwt));
    }

    /** El usuario logueado cambia su propia contraseña (manda la actual y la nueva). */
    @PutMapping("/me/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarMiContrasena(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CambioContrasenaDto dto) {
        usuariosService.cambiarContrasena(UsuarioActual.id(jwt), dto);
    }

    // --- desde acá, solo ADMIN (ver SecurityConfig) ---

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuariosDto registrar(@Valid @RequestBody UsuarioRegistroDto usuariosDto) {
        return usuariosService.create(usuariosDto);
    }

    @GetMapping
    public List<UsuariosDto> listar() {
        return usuariosService.findAll();
    }

    @GetMapping("/{id}")
    public UsuariosDto obtenerPorId(@PathVariable Long id) {
        return usuariosService.findById(id);
    }

    @PutMapping("/{id}")
    public UsuariosDto actualizar(@PathVariable Long id, @Valid @RequestBody UsuariosDto usuariosDto) {
        return usuariosService.update(id, usuariosDto);
    }

    /** Resetea la contraseña de otro usuario (no hace falta la actual). */
    @PutMapping("/{id}/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetearContrasena(@PathVariable Long id, @Valid @RequestBody CambioContrasenaDto dto) {
        usuariosService.resetearContrasena(id, dto);
    }

    @PatchMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        usuariosService.desactivarUsuario(id);
    }

    @PatchMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        usuariosService.activarUsuario(id);
    }
}
