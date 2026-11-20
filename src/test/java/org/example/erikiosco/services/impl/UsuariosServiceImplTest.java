package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.entity.Rol;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.security.TokenService;
import org.example.erikiosco.exception.UnauthorizedException;
import org.example.erikiosco.mappers.UsuariosMapper;
import org.example.erikiosco.repository.UsuariosRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuariosServiceImplTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // costo bajo para que el test sea rápido
    private UsuariosRepository repo;
    private UsuariosServiceImpl service;
    private UsuariosEntity usuario;

    @BeforeEach
    void setUp() {
        repo = mock(UsuariosRepository.class);
        TokenService tokens = mock(TokenService.class);
        when(tokens.generar(any())).thenReturn(new TokenService.Token("token-de-prueba", Instant.now()));
        service = new UsuariosServiceImpl(repo, new UsuariosMapper(), encoder, tokens, mock(AuditoriaService.class));

        usuario = new UsuariosEntity();
        usuario.setId(1L);
        usuario.setNombre("eri");
        usuario.setRol(Rol.ADMIN);
        usuario.setActivo(true);
        when(repo.findByNombre("eri")).thenReturn(Optional.of(usuario));
    }

    @Test
    void login_conHashBcrypt() {
        usuario.setContrasena(encoder.encode("secreta1"));

        assertEquals(1L, service.login(login("eri", "secreta1")).getId());
        assertThrows(UnauthorizedException.class, () -> service.login(login("eri", "otra")));
    }

    @Test
    void login_conContrasenaViejaEnTextoPlano_laMigraABcrypt() {
        usuario.setContrasena("secreta1");

        service.login(login("eri", "secreta1"));

        assertNotEquals("secreta1", usuario.getContrasena());
        assertTrue(encoder.matches("secreta1", usuario.getContrasena()));
    }

    @Test
    void login_usuarioInexistenteYContrasenaMala_mismoMensaje() {
        usuario.setContrasena(encoder.encode("secreta1"));
        when(repo.findByNombre("nadie")).thenReturn(Optional.empty());

        String a = assertThrows(UnauthorizedException.class, () -> service.login(login("nadie", "x"))).getMessage();
        String b = assertThrows(UnauthorizedException.class, () -> service.login(login("eri", "x"))).getMessage();
        assertEquals(a, b);
    }

    private UsuarioLoginDto login(String nombre, String contrasena) {
        UsuarioLoginDto dto = new UsuarioLoginDto();
        dto.setNombre(nombre);
        dto.setContrasena(contrasena);
        return dto;
    }
}
