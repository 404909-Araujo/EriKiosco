package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.exception.UnauthorizedException;
import org.example.erikiosco.mappers.UsuariosMapper;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.security.crypto.password.PasswordEncoder;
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
        user.setRol(usuarioDto.getRol().trim());
        user.setActivo(true);
        user.setContrasena(passwordEncoder.encode(usuarioDto.getContrasena()));

        return usuariosMapper.toDTO(usuariosRepository.save(user));
    }

    @Override
    @Transactional
    public UsuariosDto update(Long id, UsuariosDto usuarioDto) {
        UsuariosEntity user = buscarUsuario(id);
        String nombre = usuarioDto.getNombre().trim();
        if (!nombre.equals(user.getNombre()) && usuariosRepository.existsByNombre(nombre)) {
            throw new BusinessException("Ya existe un usuario llamado " + nombre);
        }
        user.setNombre(nombre);
        user.setRol(usuarioDto.getRol().trim());

        return usuariosMapper.toDTO(user);
    }

    @Override
    @Transactional
    public void desactivarUsuario(Long id) {
        buscarUsuario(id).setActivo(false);
    }

    @Override
    @Transactional
    public void activarUsuario(Long id) {
        buscarUsuario(id).setActivo(true);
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

        UsuarioLoginResponseDto response = new UsuarioLoginResponseDto();
        response.setId(u.getId());
        response.setNombre(u.getNombre());
        response.setRol(u.getRol());
        return response;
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
