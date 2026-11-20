package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.CambioContrasenaDto;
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
import org.example.erikiosco.security.TokenService;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuariosServiceImpl implements UsuariosService {

    // mismo mensaje si no existe el usuario o si la contraseña está mal,
    // para no revelar qué nombres de usuario existen
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos";

    private final UsuariosRepository usuariosRepository;
    private final UsuariosMapper usuariosMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuditoriaService auditoria;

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
