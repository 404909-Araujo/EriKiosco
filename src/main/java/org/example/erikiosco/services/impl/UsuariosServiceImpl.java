package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.CambioContrasenaDto;
import org.example.erikiosco.DTO.CodigoRecuperacionDto;
import org.example.erikiosco.DTO.PrimerAdminDto;
import org.example.erikiosco.DTO.RecuperacionAdminDto;
import org.example.erikiosco.DTO.RecuperacionDto;
import org.example.erikiosco.DTO.SolicitudCuentaDto;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.entity.Rol;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.exception.UnauthorizedException;
import org.example.erikiosco.mappers.UsuariosMapper;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.security.RecuperacionProperties;
import org.example.erikiosco.security.TokenService;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuariosServiceImpl implements UsuariosService {

    // mismo mensaje si no existe el usuario o si la contraseña está mal,
    // para no revelar qué nombres de usuario existen
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos";

    // Códigos de recuperación: sin 0/O ni 1/I para que no se confundan al copiarlos a mano.
    private static final String ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LARGO_CODIGO = 10;
    private static final int MAX_INTENTOS_CODIGO = 5;
    private static final Duration VIGENCIA_CODIGO = Duration.ofHours(24);
    private static final String CODIGO_INVALIDO = "Usuario o código incorrectos";
    private static final SecureRandom AZAR = new SecureRandom();

    // Tope de cuentas sin activar: evita que alguien llene la base de solicitudes.
    private static final int MAX_SOLICITUDES_PENDIENTES = 20;

    private final UsuariosRepository usuariosRepository;
    private final UsuariosMapper usuariosMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuditoriaService auditoria;
    private final RecuperacionProperties recuperacion;

    @Override
    @Transactional(readOnly = true)
    public UsuariosDto findById(Long id) {
        return usuariosMapper.toDTO(buscarUsuario(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuariosDto> findAll() {
        return usuariosRepository.findAll().stream().map(usuariosMapper::toDTO).toList();
    }

    @Override
    @Transactional
    public UsuariosDto create(UsuarioRegistroDto usuarioDto) {
        String nombre = usuarioDto.getNombre().trim();
        if (usuariosRepository.existsByNombre(nombre)) {
            throw new BusinessException("Ya existe un usuario llamado " + nombre);
        }

        UsuariosEntity user = new UsuariosEntity();
        user.setNombre(nombre);
        user.setRol(usuarioDto.getRol());
        user.setActivo(true);
        user.setContrasena(passwordEncoder.encode(usuarioDto.getContrasena()));

        usuariosRepository.save(user);
        auditoria.registrar("CREAR_USUARIO", "Usuario", user.getId(), user.getNombre() + " (" + user.getRol() + ")");
        return usuariosMapper.toDTO(user);
    }

    @Override
    @Transactional
    public UsuariosDto update(Long id, UsuariosDto usuarioDto) {
        UsuariosEntity user = buscarUsuario(id);
        String nombre = usuarioDto.getNombre().trim();
        if (!nombre.equals(user.getNombre()) && usuariosRepository.existsByNombre(nombre)) {
            throw new BusinessException("Ya existe un usuario llamado " + nombre);
        }
        if (usuarioDto.getRol() != Rol.ADMIN) {
            verificarQueNoEsElUltimoAdmin(user);
        }
        if (user.getRol() != usuarioDto.getRol() || !user.getNombre().equals(nombre)) {
            auditoria.registrar("MODIFICAR_USUARIO", "Usuario", user.getId(),
                    user.getNombre() + " (" + user.getRol() + ") -> " + nombre + " (" + usuarioDto.getRol() + ")");
        }
        user.setNombre(nombre);
        user.setRol(usuarioDto.getRol());

        return usuariosMapper.toDTO(user);
    }

    @Override
    @Transactional
    public void desactivarUsuario(Long id) {
        UsuariosEntity user = buscarUsuario(id);
        verificarQueNoEsElUltimoAdmin(user);
        user.setActivo(false);
        auditoria.registrar("DESACTIVAR_USUARIO", "Usuario", user.getId(), user.getNombre());
    }

    @Override
    @Transactional
    public void activarUsuario(Long id) {
        UsuariosEntity user = buscarUsuario(id);
        user.setActivo(true);
        auditoria.registrar("ACTIVAR_USUARIO", "Usuario", user.getId(), user.getNombre());
    }

    @Override
    @Transactional
    public UsuarioLoginResponseDto login(UsuarioLoginDto loginDto) {
        UsuariosEntity u = usuariosRepository.findByNombre(loginDto.getNombre().trim())
                .orElseThrow(() -> new UnauthorizedException(CREDENCIALES_INVALIDAS));

        if (!contrasenaCorrecta(u, loginDto.getContrasena())) {
            throw new UnauthorizedException(CREDENCIALES_INVALIDAS);
        }
        if (!u.getActivo()) {
            throw new UnauthorizedException("El usuario está inactivo");
        }

        return respuestaDeLogin(u);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean requiereAdminInicial() {
        return usuariosRepository.count() == 0;
    }

    /**
     * Solo puede usarse con la base vacía. La comprobación y el alta van en la misma transacción
     * serializable para que dos peticiones simultáneas no creen dos administradores.
     */
    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public synchronized UsuarioLoginResponseDto crearAdminInicial(PrimerAdminDto dto) {
        if (usuariosRepository.count() > 0) {
            throw new BusinessException("El sistema ya tiene usuarios. Iniciá sesión.");
        }
        String nombre = dto.getNombre().trim();
        if (usuariosRepository.existsByNombre(nombre)) {
            throw new BusinessException("Ya existe un usuario llamado " + nombre);
        }

        UsuariosEntity admin = new UsuariosEntity();
        admin.setNombre(nombre);
        admin.setRol(Rol.ADMIN);
        admin.setActivo(true);
        admin.setContrasena(passwordEncoder.encode(dto.getContrasena()));

        usuariosRepository.save(admin);
        auditoria.registrar("CREAR_ADMIN_INICIAL", "Usuario", admin.getId(), admin.getNombre());
        return respuestaDeLogin(admin);
    }

    /**
     * Sin sesión: cualquiera puede pedir una cuenta de cajero, pero queda inactiva. El ADMIN la
     * revisa y la activa desde Usuarios. No se puede usar antes de que exista un ADMIN.
     */
    @Override
    @Transactional
    public synchronized String solicitarCuenta(SolicitudCuentaDto dto) {
        if (usuariosRepository.count() == 0) {
            throw new BusinessException("El sistema todavía no tiene administrador. Creá el primero desde la pantalla de entrada.");
        }
        String nombre = dto.getNombre().trim();
        if (usuariosRepository.existsByNombre(nombre)) {
            throw new BusinessException("Ya existe un usuario llamado " + nombre);
        }
        if (usuariosRepository.countByActivoFalse() >= MAX_SOLICITUDES_PENDIENTES) {
            throw new BusinessException("Hay demasiadas cuentas pendientes. Pedile a un ADMIN que revise Usuarios.");
        }

        UsuariosEntity user = new UsuariosEntity();
        user.setNombre(nombre);
        user.setRol(Rol.CAJERO);
        user.setActivo(false);
        user.setContrasena(passwordEncoder.encode(dto.getContrasena()));

        usuariosRepository.save(user);
        auditoria.registrar("SOLICITAR_CUENTA", "Usuario", user.getId(), user.getNombre());
        return "Tu cuenta quedó creada. Un administrador tiene que activarla antes de que puedas entrar.";
    }

    private UsuarioLoginResponseDto respuestaDeLogin(UsuariosEntity u) {
        TokenService.Token token = tokenService.generar(u);
        UsuarioLoginResponseDto response = new UsuarioLoginResponseDto();
        response.setToken(token.valor());
        response.setExpiraEn(token.expiraEn());
        response.setId(u.getId());
        response.setNombre(u.getNombre());
        response.setRol(u.getRol());
        return response;
    }

    @Override
    @Transactional
    public void cambiarContrasena(Long id, CambioContrasenaDto dto) {
        UsuariosEntity u = buscarUsuario(id);
        if (dto.getContrasenaActual() == null || !contrasenaCorrecta(u, dto.getContrasenaActual())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }
        u.setContrasena(passwordEncoder.encode(dto.getContrasenaNueva()));
    }

    @Override
    @Transactional
    public void resetearContrasena(Long id, CambioContrasenaDto dto) {
        UsuariosEntity user = buscarUsuario(id);
        user.setContrasena(passwordEncoder.encode(dto.getContrasenaNueva()));
        auditoria.registrar("RESETEAR_CONTRASENA", "Usuario", user.getId(), "Se cambió la contraseña de " + user.getNombre());
    }

    @Override
    @Transactional
    public CodigoRecuperacionDto generarCodigoRecuperacion(Long id) {
        UsuariosEntity user = buscarUsuario(id);
        String codigo = codigoAleatorio();
        LocalDateTime expira = LocalDateTime.now().plus(VIGENCIA_CODIGO);
        user.setCodigoRecuperacion(passwordEncoder.encode(codigo));
        user.setCodigoRecuperacionExpira(expira);
        user.setCodigoRecuperacionIntentos(0);
        auditoria.registrar("GENERAR_CODIGO_RECUPERACION", "Usuario", user.getId(),
                "Se generó un código de recuperación para " + user.getNombre());
        return new CodigoRecuperacionDto(user.getNombre(), codigo, expira);
    }

    /**
     * Sin sesión: cambia la contraseña con un código de un solo uso.
     * Los intentos fallidos se guardan aunque la operación falle (noRollbackFor), así no se puede
     * probar el código indefinidamente.
     */
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public void recuperarContrasena(RecuperacionDto dto) {
        UsuariosEntity u = usuariosRepository.findByNombre(dto.getNombre().trim())
                .orElseThrow(() -> new BusinessException(CODIGO_INVALIDO));
        if (!Boolean.TRUE.equals(u.getActivo())) {
            throw new BusinessException("El usuario está inactivo");
        }
        if (u.getCodigoRecuperacion() == null || u.getCodigoRecuperacionExpira() == null) {
            throw new BusinessException(CODIGO_INVALIDO);
        }
        if (u.getCodigoRecuperacionExpira().isBefore(LocalDateTime.now())) {
            limpiarCodigoRecuperacion(u);
            throw new BusinessException("El código venció. Pedile a un ADMIN que genere uno nuevo");
        }

        int intentos = u.getCodigoRecuperacionIntentos() == null ? 0 : u.getCodigoRecuperacionIntentos();
        if (intentos >= MAX_INTENTOS_CODIGO) {
            limpiarCodigoRecuperacion(u);
            throw new BusinessException("Demasiados intentos con este código. Pedí uno nuevo");
        }
        if (!passwordEncoder.matches(dto.getCodigo().trim(), u.getCodigoRecuperacion())) {
            u.setCodigoRecuperacionIntentos(intentos + 1);
            if (intentos + 1 >= MAX_INTENTOS_CODIGO) {
                limpiarCodigoRecuperacion(u);
            }
            throw new BusinessException(CODIGO_INVALIDO);
        }

        u.setContrasena(passwordEncoder.encode(dto.getContrasenaNueva()));
        limpiarCodigoRecuperacion(u);
        auditoria.registrar("RECUPERAR_CONTRASENA", "Usuario", u.getId(),
                "Se recuperó la contraseña de " + u.getNombre() + " con un código");
    }

    /**
     * Última vía si nadie puede entrar: resetea la contraseña de un ADMIN con la clave maestra
     * configurada en el servidor. Si la clave no está configurada, la vía queda deshabilitada.
     */
    @Override
    @Transactional
    public void recuperarAdmin(RecuperacionAdminDto dto) {
        String claveEsperada = recuperacion == null ? null : recuperacion.clave();
        if (claveEsperada == null || claveEsperada.isBlank()) {
            throw new BusinessException("La recuperación de ADMIN no está habilitada en este servidor");
        }
        if (!claveCoincide(dto.getClave(), claveEsperada)) {
            throw new BusinessException("Clave de recuperación incorrecta");
        }
        UsuariosEntity u = usuariosRepository.findByNombre(dto.getNombre().trim())
                .orElseThrow(() -> new BusinessException("Usuario o clave de recuperación incorrectos"));
        if (u.getRol() != Rol.ADMIN) {
            throw new BusinessException("Solo se puede recuperar una cuenta ADMIN por esta vía");
        }

        u.setContrasena(passwordEncoder.encode(dto.getContrasenaNueva()));
        limpiarCodigoRecuperacion(u);
        auditoria.registrar("RECUPERAR_ADMIN", "Usuario", u.getId(),
                "Se recuperó la contraseña de " + u.getNombre() + " con la clave maestra");
    }

    private static String codigoAleatorio() {
        StringBuilder sb = new StringBuilder(LARGO_CODIGO);
        for (int i = 0; i < LARGO_CODIGO; i++) {
            sb.append(ALFABETO_CODIGO.charAt(AZAR.nextInt(ALFABETO_CODIGO.length())));
        }
        return sb.substring(0, LARGO_CODIGO / 2) + "-" + sb.substring(LARGO_CODIGO / 2);
    }

    private static void limpiarCodigoRecuperacion(UsuariosEntity u) {
        u.setCodigoRecuperacion(null);
        u.setCodigoRecuperacionExpira(null);
        u.setCodigoRecuperacionIntentos(0);
    }

    /** Compara sin cortar en el primer byte distinto, para no filtrar la clave por tiempo. */
    private static boolean claveCoincide(String dada, String esperada) {
        if (dada == null) {
            return false;
        }
        return MessageDigest.isEqual(
                dada.getBytes(StandardCharsets.UTF_8),
                esperada.getBytes(StandardCharsets.UTF_8));
    }

    /** Siempre tiene que quedar al menos un ADMIN activo, si no nadie podría administrar el sistema. */
    private void verificarQueNoEsElUltimoAdmin(UsuariosEntity user) {
        boolean esAdminActivo = user.getRol() == Rol.ADMIN && user.getActivo();
        if (esAdminActivo && usuariosRepository.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new BusinessException("No se puede: " + user.getNombre() + " es el único ADMIN activo");
        }
    }

    /**
     * Compara contra el hash BCrypt. Los usuarios creados antes de usar BCrypt tienen
     * la contraseña en texto plano: si coincide, se reemplaza por el hash en el momento.
     */
    private boolean contrasenaCorrecta(UsuariosEntity u, String contrasena) {
        String guardada = u.getContrasena();
        if (esHashBcrypt(guardada)) {
            return passwordEncoder.matches(contrasena, guardada);
        }
        if (guardada.equals(contrasena)) {
            u.setContrasena(passwordEncoder.encode(contrasena));
            return true;
        }
        return false;
    }

    private static boolean esHashBcrypt(String valor) {
        return valor != null && valor.length() == 60
                && (valor.startsWith("$2a$") || valor.startsWith("$2b$") || valor.startsWith("$2y$"));
    }

    private UsuariosEntity buscarUsuario(Long id) {
        return usuariosRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el usuario " + id));
    }
}
