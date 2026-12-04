package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.CambioContrasenaDto;
import org.example.erikiosco.DTO.CodigoRecuperacionDto;
import org.example.erikiosco.DTO.EstadoInicialDto;
import org.example.erikiosco.DTO.PrimerAdminDto;
import org.example.erikiosco.DTO.RecuperacionAdminDto;
import org.example.erikiosco.DTO.RecuperacionDto;
import org.example.erikiosco.DTO.SolicitudCuentaDto;
import org.example.erikiosco.DTO.SolicitudCuentaResponseDto;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.security.UsuarioActual;
import org.example.erikiosco.services.UsuariosService;
import org.example.erikiosco.services.WhatsappService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuariosController {

    /** Nombre ficticio con el que IntentosDeLogin frena los intentos contra la clave maestra. */
    private static final String CLAVE_FRENO_RECUPERACION_ADMIN = "recuperacion-admin";

    private final UsuariosService usuariosService;
    private final org.example.erikiosco.security.IntentosDeLogin intentosDeLogin;
    private final WhatsappService whatsapp;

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

    /**
     * Público. Cambia la contraseña con un código de recuperación de un solo uso (lo genera un ADMIN
     * desde Usuarios). El código vence a las 24 horas y se bloquea después de varios intentos.
     */
    @PostMapping("/recuperacion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recuperarContrasena(@Valid @RequestBody RecuperacionDto dto) {
        usuariosService.recuperarContrasena(dto);
    }

    /**
     * Público. Última vía cuando nadie puede entrar: resetea la contraseña de un ADMIN con la clave
     * maestra del servidor (RECUPERACION_CLAVE). Usa el mismo freno contra la fuerza bruta que el login.
     */
    @PostMapping("/recuperacion/admin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recuperarAdmin(@Valid @RequestBody RecuperacionAdminDto dto,
                               jakarta.servlet.http.HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        intentosDeLogin.verificar(CLAVE_FRENO_RECUPERACION_ADMIN, ip);
        try {
            usuariosService.recuperarAdmin(dto);
            intentosDeLogin.exito(CLAVE_FRENO_RECUPERACION_ADMIN);
        } catch (org.example.erikiosco.exception.BusinessException e) {
            intentosDeLogin.fallo(CLAVE_FRENO_RECUPERACION_ADMIN, ip);
            throw e;
        }
    }

    /**
     * Público. Dice si la base está vacía y hay que crear el primer ADMIN. Lo consulta la pantalla
     * de login para mostrar el formulario de primer uso en vez del login.
     */
    @GetMapping("/primer-admin")
    public EstadoInicialDto estadoInicial() {
        return new EstadoInicialDto(usuariosService.requiereAdminInicial());
    }

    /**
     * Público. Crea el primer ADMIN y deja la sesión iniciada. Solo funciona si todavía no hay
     * ningún usuario: una vez creado, responde 409.
     */
    @PostMapping("/primer-admin")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioLoginResponseDto crearAdminInicial(@Valid @RequestBody PrimerAdminDto dto) {
        return usuariosService.crearAdminInicial(dto);
    }

    /**
     * Público. Pide una cuenta de cajero desde la pantalla de entrada. Queda inactiva: un ADMIN
     * tiene que activarla en Usuarios antes de que la persona pueda iniciar sesión.
     */
    @PostMapping("/solicitar-cuenta")
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitudCuentaResponseDto solicitarCuenta(@Valid @RequestBody SolicitudCuentaDto dto) {
        return new SolicitudCuentaResponseDto(usuariosService.solicitarCuenta(dto));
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

    /**
     * Genera un código de recuperación de un solo uso para ese usuario. El código se muestra una
     * sola vez: después queda guardado hasheado y no se puede volver a ver.
     *
     * <p>Si el WhatsApp del kiosco está configurado, además se manda solo a ese número. El código se
     * devuelve igual, así que si no hay internet el ADMIN lo puede dictar.
     */
    @PostMapping("/{id}/codigo-recuperacion")
    public CodigoRecuperacionDto generarCodigoRecuperacion(@PathVariable Long id) {
        CodigoRecuperacionDto dto = usuariosService.generarCodigoRecuperacion(id);
        dto.setEnvioWhatsapp(
                whatsapp.enviarCodigo(id, dto.getNombre(), dto.getCodigo(), dto.getExpiraEn()).name());
        return dto;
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
